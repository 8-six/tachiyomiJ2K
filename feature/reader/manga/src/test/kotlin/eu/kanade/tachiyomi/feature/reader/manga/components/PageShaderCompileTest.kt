package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.HardwareRenderer
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorPreset
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderColorMatrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Robolectric's native graphics run Skia's AGSL compiler, so the generated shaders are compiled and drawn here. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageShaderCompileTest {
    @Test
    fun `every combination of effects compiles as AGSL`() {
        val all = PageShader.SHARPEN or PageShader.MATRIX or PageShader.LUT

        for (flags in 0..all) RuntimeShader(PageShader.source(flags))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a broken source does not compile, so the test above checks something`() {
        RuntimeShader("half4 main(float2 p) { return undefinedName; }")
    }

    @Test
    fun `the matrix pass inverts like the page colour filter`() {
        val matrix =
            checkNotNull(
                ReaderColorMatrix
                    .build(isGrayscale = false, isInverted = true, preset = ColorPreset.NONE, contrast = 0),
            )
        val (columns, offset) = PageShader.matrixUniforms(matrix)
        val shader = shader(PageShader.MATRIX)

        shader.setFloatUniform(PageShader.COLOR_MATRIX, columns)
        shader.setFloatUniform(PageShader.COLOR_OFFSET, offset)

        assertColor(expected = 0xFF33AACC.toInt(), actual = draw(shader, color = 0xFFCC5533.toInt()))
    }

    @Test
    fun `the LUT pass looks colours up in the strip`() {
        // A 2-step table that swaps red and blue: entry (r, g, b) holds (b, g, r).
        val size = 2
        val strip = IntArray(size * size * size)

        for (blue in 0 until size) {
            for (green in 0 until size) {
                for (red in 0 until size) {
                    strip[green * size * size + blue * size + red] =
                        OPAQUE or (blue * CHANNEL_MAX shl RED_SHIFT) or (green * CHANNEL_MAX shl GREEN_SHIFT) or
                        red * CHANNEL_MAX
                }
            }
        }

        val texture = Bitmap.createBitmap(strip, size * size, size, Bitmap.Config.ARGB_8888)
        val shader = shader(PageShader.LUT)

        shader.setInputShader(
            PageShader.LUT_TEXTURE,
            BitmapShader(texture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
            },
        )
        shader.setFloatUniform(PageShader.LUT_SIZE, size.toFloat())

        assertColor(expected = 0xFF0000FF.toInt(), actual = draw(shader, color = 0xFFFF0000.toInt()))
        assertColor(expected = 0xFFFFFF00.toInt(), actual = draw(shader, color = 0xFF00FFFF.toInt()))
    }

    @Test
    fun `sharpening leaves a flat page as it is`() {
        val shader = shader(PageShader.SHARPEN)

        shader.setFloatUniform(PageShader.AMOUNT, 1f)

        assertColor(expected = 0xFF808080.toInt(), actual = draw(shader, color = 0xFF808080.toInt()))
    }

    @Test
    fun `sharpening brightens the light side of an edge`() {
        val shader = shader(PageShader.SHARPEN)
        val page = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)

        page.eraseColor(LIGHT)

        for (y in 0 until SIDE) {
            for (x in 0 until SIDE / 2) page.setPixel(x, y, DARK)
        }

        shader.setFloatUniform(PageShader.AMOUNT, 1f)

        val sharpened = draw(shader, page) and CHANNEL_MAX
        val plain = draw(shader(flags = 0), page) and CHANNEL_MAX

        assertTrue("sharpened $sharpened, plain $plain", sharpened > plain + MIN_SHARPENING)
    }

    private fun shader(flags: Int): RuntimeShader = RuntimeShader(PageShader.source(flags))

    // Draws a flat page of color through the shader and reads the middle pixel, in the image reader's byte order.
    private fun draw(
        shader: RuntimeShader,
        color: Int,
    ): Int = draw(shader, page = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888).apply { eraseColor(color) })

    private fun draw(
        shader: RuntimeShader,
        page: Bitmap,
    ): Int {
        shader.setInputShader(PageShader.CONTENT, BitmapShader(page, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))

        // AGSL only draws on a hardware canvas.
        val node = RenderNode("page").apply { setPosition(0, 0, SIDE, SIDE) }
        val canvas = node.beginRecording()

        canvas.drawPaint(Paint().apply { this.shader = shader })
        node.endRecording()

        val imageReader =
            ImageReader.newInstance(
                SIDE,
                SIDE,
                PixelFormat.RGBA_8888,
                1,
                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
            )

        imageReader.use { reader ->
            val renderer = HardwareRenderer()

            renderer.setSurface(reader.surface)
            renderer.setContentRoot(node)
            renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()
            reader.acquireNextImage().use { image ->
                val plane = image.planes[0]
                val buffer = plane.buffer
                val at = SIDE / 2 * plane.rowStride + SIDE / 2 * plane.pixelStride
                val first = buffer.get(at).toInt() and CHANNEL_MAX
                val second = buffer.get(at + 1).toInt() and CHANNEL_MAX
                val third = buffer.get(at + 2).toInt() and CHANNEL_MAX

                renderer.destroy()

                return OPAQUE or (first shl RED_SHIFT) or (second shl GREEN_SHIFT) or third
            }
        }
    }

    // Compared with the expected colour drawn through the plain pass, so the reader's channel order does not matter.
    private fun assertColor(
        expected: Int,
        actual: Int,
    ) {
        val reference = draw(shader(flags = 0), color = expected)

        listOf(RED_SHIFT, GREEN_SHIFT, 0).forEach { shift ->
            val wanted = reference ushr shift and CHANNEL_MAX
            val drawn = actual ushr shift and CHANNEL_MAX

            assertEquals("channel at $shift of ${Integer.toHexString(actual)}", wanted.toFloat(), drawn.toFloat(), 2f)
        }
    }

    private companion object {
        const val SIDE = 8
        const val DARK = 0xFF404040.toInt()
        const val LIGHT = 0xFFC0C0C0.toInt()

        // Contrast-adaptive sharpening at full strength lifts this edge from 0xC0 to about 0xDA.
        const val MIN_SHARPENING = 16
        const val OPAQUE = 0xFF shl 24
        const val CHANNEL_MAX = 0xFF
        const val RED_SHIFT = 16
        const val GREEN_SHIFT = 8
    }
}
