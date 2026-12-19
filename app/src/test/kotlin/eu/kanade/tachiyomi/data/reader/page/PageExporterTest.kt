package eu.kanade.tachiyomi.data.reader.page

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import eu.kanade.tachiyomi.feature.reader.manga.state.ExportedPage
import eu.kanade.tachiyomi.feature.reader.manga.state.PageImage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageExporterTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val gallery = RecordingGallery()

    @Test
    fun `a single page is saved as it is, named after the work, chapter and page`() =
        runTest {
            val png = image(width = 4, height = 6, color = Color.RED)

            val isSaved = exporter().save(page(first = PageImage(number = 3, bytes = png)))

            assertTrue(isSaved)
            val (file, folder) = gallery.saved.single()

            assertEquals("Work - Chapter 1 - 3.png", file.name)
            assertEquals("image/png", file.mimeType)
            assertArrayEquals(png, file.bytes)
            assertEquals("Pictures/Tachi/Work", folder)
        }

    @Test
    fun `a page that is not an image or that the gallery refuses is not saved`() =
        runTest {
            val isNotImageSaved = exporter().save(page(first = PageImage(number = 1, bytes = "<html>".toByteArray())))

            gallery.isAccepting = false
            val isRefusedSaved = exporter().save(page(first = smallPage(number = 1, color = Color.RED)))

            assertFalse(isNotImageSaved)
            assertFalse(isRefusedSaved)
            assertTrue(gallery.saved.isEmpty())
        }

    @Test
    fun `two pages are joined into one jpeg, the first on the left, over the background`() =
        runTest {
            val first = PageImage(number = 4, bytes = image(width = 10, height = 20, color = Color.RED))
            val second = PageImage(number = 5, bytes = image(width = 10, height = 10, color = Color.BLUE))

            exporter().save(page(first = first, second = second, isFirstOnLeft = true, background = Color.BLACK))

            val file = gallery.saved.single().first
            val joined = BitmapFactory.decodeByteArray(file.bytes, 0, file.bytes.size)

            assertEquals("Work - Chapter 1 - 4-5.jpg", file.name)
            assertEquals("image/jpeg", file.mimeType)
            assertEquals(20, joined.width)
            assertEquals(20, joined.height)
            assertColor(expected = Color.RED, actual = joined.getPixel(5, 10))
            assertColor(expected = Color.BLUE, actual = joined.getPixel(15, 10))
            // The shorter page sits in the middle, so the background shows above it.
            assertColor(expected = Color.BLACK, actual = joined.getPixel(15, 1))
        }

    @Test
    fun `in right to left reading the first page goes on the right`() =
        runTest {
            val first = PageImage(number = 4, bytes = image(width = 10, height = 10, color = Color.RED))
            val second = PageImage(number = 5, bytes = image(width = 10, height = 10, color = Color.BLUE))

            exporter().save(page(first = first, second = second, isFirstOnLeft = false))

            val file = gallery.saved.single().first
            val joined = BitmapFactory.decodeByteArray(file.bytes, 0, file.bytes.size)

            assertColor(expected = Color.BLUE, actual = joined.getPixel(5, 5))
            assertColor(expected = Color.RED, actual = joined.getPixel(15, 5))
        }

    @Test
    fun `a pair with an unreadable page is not saved`() =
        runTest {
            val first = smallPage(number = 1, color = Color.RED)
            val second = PageImage(number = 2, bytes = "broken".toByteArray())

            assertFalse(exporter().save(page(first = first, second = second)))
            assertTrue(gallery.saved.isEmpty())
        }

    @Test
    fun `sharing replaces the last shared page and returns its uri`() =
        runTest {
            val folder = File(temporary.root, "shared_image")
            val exporter = exporter(shareFolder = folder)

            exporter.share(page(first = smallPage(number = 1, color = Color.RED)))
            val uri = exporter.share(page(first = smallPage(number = 2, color = Color.BLUE)))

            assertEquals("file://Work - Chapter 1 - 2.png", uri)
            assertEquals(listOf("Work - Chapter 1 - 2.png"), folder.list()?.toList())
        }

    @Test
    fun `sharing fails when the page is not an image or cannot be written`() =
        runTest {
            val blocked = temporary.newFile("blocked")
            val notImage = exporter().share(page(first = PageImage(number = 1, bytes = ByteArray(0))))
            val unwritable =
                exporter(shareFolder = File(blocked, "shared_image"))
                    .share(page(first = smallPage(number = 1, color = Color.RED)))

            assertNull(notImage)
            assertNull(unwritable)
        }

    private fun exporter(shareFolder: File = File(temporary.root, "share")): PageExporter =
        PageExporter(
            gallery = gallery,
            picturesFolder = { workTitle -> "Pictures/Tachi/$workTitle" },
            shareFolder = shareFolder,
            uriOf = { file -> "file://${file.name}" },
            ioDispatcher = UnconfinedTestDispatcher(),
        )

    private fun page(
        first: PageImage,
        second: PageImage? = null,
        isFirstOnLeft: Boolean = true,
        background: Int = Color.WHITE,
    ): ExportedPage =
        ExportedPage(
            workTitle = "Work",
            chapterTitle = "Chapter 1",
            first = first,
            second = second,
            isFirstOnLeft = isFirstOnLeft,
            background = background,
        )

    private fun smallPage(
        number: Int,
        color: Int,
    ): PageImage = PageImage(number = number, bytes = image(width = 2, height = 2, color = color))

    private fun image(
        width: Int,
        height: Int,
        color: Int,
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

        return ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            output.toByteArray()
        }
    }

    // JPEG shifts colours a little, so each channel only has to be close.
    private fun assertColor(
        expected: Int,
        actual: Int,
    ) {
        val channels = listOf(Color::red, Color::green, Color::blue)

        assertTrue(
            "expected ${Integer.toHexString(expected)} but was ${Integer.toHexString(actual)}",
            channels.all { channel -> abs(channel(expected) - channel(actual)) <= COLOR_TOLERANCE },
        )
    }

    private class RecordingGallery : PageGallery {
        var isAccepting = true
        val saved = mutableListOf<Pair<PageFile, String>>()

        override fun save(
            file: PageFile,
            folder: String,
        ): Boolean {
            if (isAccepting) saved += file to folder

            return isAccepting
        }
    }

    private companion object {
        const val COLOR_TOLERANCE = 8
    }
}
