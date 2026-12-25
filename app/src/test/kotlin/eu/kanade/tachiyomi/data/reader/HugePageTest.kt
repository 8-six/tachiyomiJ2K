package eu.kanade.tachiyomi.data.reader

import android.graphics.Bitmap
import android.graphics.RenderNode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.graphics.createBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HugePageTest {
    @Test
    fun aPageTooLargeForTheCanvasIsDrawnSmaller() {
        val page = decoded(width = 1600, height = 25_000)

        assertDrawn(page)
        assertEquals(800, page.width)
        assertEquals(12_500, page.height)
    }

    @Test
    fun aTallPageThatFitsKeepsItsPixels() {
        val page = decoded(width = 800, height = 20_000)

        assertEquals(800, page.width)
        assertDrawn(page)
    }

    private fun decoded(
        width: Int,
        height: Int,
    ): ImageBitmap {
        val source = createBitmap(width = width, height = height, config = Bitmap.Config.RGB_565)
        val bytes =
            ByteArrayOutputStream().use { output ->
                assertTrue(source.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }

        source.recycle()

        val result = decodePageBitmap(bytes)

        assertTrue("$result", result is ChapterContentResult.Ready)

        return (result as ChapterContentResult.Ready).content
    }

    // The canvas of a hardware-drawn view throws "trying to draw too large bitmap" while it records.
    private fun assertDrawn(page: ImageBitmap) {
        val node = RenderNode("page")

        node.beginRecording().drawBitmap(page.asAndroidBitmap(), 0f, 0f, null)
        node.endRecording()
    }
}
