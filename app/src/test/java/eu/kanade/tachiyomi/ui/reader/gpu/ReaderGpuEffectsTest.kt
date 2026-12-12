package eu.kanade.tachiyomi.ui.reader.gpu

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX -->
class ReaderGpuEffectsTest {
    @Test
    fun `only the effects asked for are in the shader`() {
        val sharpenOnly = ReaderGpuEffects.shaderSource(1)
        assertTrue("amount" in sharpenOnly)
        assertFalse("matrix" in sharpenOnly)
        assertFalse("lut" in sharpenOnly)

        val all = ReaderGpuEffects.shaderSource(1 or 2 or 4)
        assertTrue("uniform float amount;" in all)
        assertTrue("uniform float4x4 matrix;" in all)
        assertTrue("uniform shader lut;" in all)
        // Sharpening reads the page as drawn, the LUT grades last
        assertTrue(all.indexOf("content.eval(p + float2") < all.indexOf("matrix * u"))
        assertTrue(all.indexOf("matrix * u") < all.indexOf("lut.eval"))
        assertTrue(all.trimEnd().endsWith("return c;\n}"))
    }

    @Test
    fun `color matrix is packed column major with offsets in 0 to 1`() {
        // Inverted colors: -1 on the diagonal, 255 offsets
        val invert =
            floatArrayOf(
                -1f,
                0f,
                0f,
                0f,
                255f,
                0f,
                -1f,
                0f,
                0f,
                255f,
                0f,
                0f,
                -1f,
                0f,
                255f,
                0f,
                0f,
                0f,
                1f,
                0f,
            )
        val (matrix, offset) = ReaderGpuEffects.matrixUniforms(invert)
        assertArrayEquals(
            floatArrayOf(-1f, 0f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, 0f, 1f),
            matrix,
            0f,
        )
        assertArrayEquals(floatArrayOf(1f, 1f, 1f, 0f), offset, 0f)

        // Row 0 column 1 (green into red) lands at column 1, row 0
        val mixed = FloatArray(20).also { it[1] = 0.5f }
        assertTrue(ReaderGpuEffects.matrixUniforms(mixed).first[4] == 0.5f)
    }
}
// 8SIX <--
