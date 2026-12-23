package eu.kanade.tachiyomi.feature.manga.state

import android.graphics.Bitmap
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CoverFileTest {
    @Test
    fun `a picture under the limit is read whole`() {
        val png = pngBytes()
        val file = CoverFile.from(ByteArrayInputStream(png))

        assertTrue(file is CoverFile.Read)
        assertEquals(png.size, (file as CoverFile.Read).bytes.size)
    }

    @Test
    fun `a file over the limit stops reading past it`() {
        var served = 0L

        // Closed by the use call below; detekt only looks at the declaration.
        @Suppress("MissingUseCall")
        val endless =
            object : InputStream() {
                override fun read(): Int = 0.also { served++ }

                override fun read(
                    buffer: ByteArray,
                    offset: Int,
                    length: Int,
                ): Int {
                    served += length

                    return length
                }
            }

        assertEquals(CoverFile.TooLarge, endless.use(CoverFile::from))
        assertTrue(served < CoverFile.READ_LIMIT_BYTES * 2L)
    }

    @Test
    fun `a photo over what a cover may store is read whole`() {
        val png = pngBytes()
        val photo = png + ByteArray(WorkCustomCover.MAX_BYTES)
        val file = CoverFile.from(ByteArrayInputStream(photo))

        assertEquals(photo.size, (file as CoverFile.Read).bytes.size)
    }

    @Test
    fun `a file that is not a picture is refused`() {
        assertEquals(CoverFile.Unreadable, CoverFile.from(ByteArrayInputStream("not a picture".toByteArray())))
    }

    private fun pngBytes(): ByteArray {
        val output = ByteArrayOutputStream()

        Bitmap
            .createBitmap(PNG_SIZE, PNG_SIZE, Bitmap.Config.ARGB_8888)
            .compress(Bitmap.CompressFormat.PNG, 100, output)

        return output.toByteArray()
    }

    private companion object {
        const val PNG_SIZE = 12
    }
}
