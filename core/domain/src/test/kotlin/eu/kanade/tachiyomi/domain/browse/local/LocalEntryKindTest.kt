package eu.kanade.tachiyomi.domain.browse.local

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LocalEntryKindTest {
    @Test
    fun `archives and books are detected by extension in any case`() {
        assertEquals(LocalEntryKind.ZIP, file("ch1.zip"))
        assertEquals(LocalEntryKind.ZIP, file("Ch1.CBZ"))
        assertEquals(LocalEntryKind.RAR, file("ch1.rar"))
        assertEquals(LocalEntryKind.RAR, file("ch1.CbR"))
        assertEquals(LocalEntryKind.EPUB, file("Book.EPUB"))
    }

    @Test
    fun `every image extension of source-local is an image`() {
        val names = listOf("jpg", "jpeg", "png", "gif", "webp", "avif", "heif", "heic", "jxl", "jp2", "bmp")

        for (extension in names) {
            assertEquals(LocalEntryKind.IMAGE, file("001.$extension"), extension)
            assertEquals(LocalEntryKind.IMAGE, file("001.${extension.uppercase()}"), extension)
        }
    }

    @Test
    fun `other files are ignored`() {
        assertNull(file("notes.txt"))
        assertNull(file("page.tiff"))
        assertNull(file("README"))
        assertNull(file("cover"))
    }

    @Test
    fun `cover images are covers and match the base name as source-local does`() {
        assertEquals(LocalEntryKind.COVER, file("cover.jpg"))
        assertEquals(LocalEntryKind.COVER, file("cover.PNG"))
        assertEquals(LocalEntryKind.IMAGE, file("Cover.jpg"))
        assertNull(file("cover.txt"))
    }

    @Test
    fun `json files and ComicInfo are details`() {
        assertEquals(LocalEntryKind.DETAILS, file("details.json"))
        assertEquals(LocalEntryKind.DETAILS, file("info.JSON"))
        assertEquals(LocalEntryKind.DETAILS, file("ComicInfo.xml"))
        assertEquals(LocalEntryKind.DETAILS, file("comicinfo.XML"))
        assertNull(file("other.xml"))
    }

    @Test
    fun `directories are detected whatever their name`() {
        assertEquals(LocalEntryKind.DIRECTORY, LocalEntryKind.detect(name = "Chapter 1.zip", isDirectory = true))
    }

    @Test
    fun `dot files and folders are hidden`() {
        assertNull(file(".nomedia"))
        assertNull(file(".cover.jpg"))
        assertNull(LocalEntryKind.detect(name = ".thumbnails", isDirectory = true))
    }

    private fun file(name: String): LocalEntryKind? = LocalEntryKind.detect(name = name, isDirectory = false)
}
