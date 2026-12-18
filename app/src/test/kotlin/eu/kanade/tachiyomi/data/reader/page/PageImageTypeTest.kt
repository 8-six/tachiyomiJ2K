package eu.kanade.tachiyomi.data.reader.page

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PageImageTypeTest {
    @Test
    fun `the format is read from the first bytes`() {
        assertEquals(PageImageType.JPEG, PageImageType.detect(bytes(0xFF, 0xD8, 0xFF, 0xE0)))
        assertEquals(PageImageType.PNG, PageImageType.detect(bytes(0x89) + "PNG\r\n".toByteArray()))
        assertEquals(PageImageType.GIF, PageImageType.detect("GIF89a".toByteArray()))
        assertEquals(PageImageType.WEBP, PageImageType.detect("RIFF\u0000\u0000\u0000\u0000WEBPVP8 ".toByteArray()))
        assertEquals(PageImageType.AVIF, PageImageType.detect(bytes(0, 0, 0, 0x1C) + "ftypavif".toByteArray()))
        assertEquals(PageImageType.HEIF, PageImageType.detect(bytes(0, 0, 0, 0x18) + "ftypheic".toByteArray()))
        assertEquals(PageImageType.JXL, PageImageType.detect(bytes(0xFF, 0x0A, 0x00)))
    }

    @Test
    fun `the extension and mime type match the format`() {
        assertEquals("jpg", PageImageType.JPEG.extension)
        assertEquals("image/webp", PageImageType.WEBP.mimeType)
    }

    @Test
    fun `text and empty files are not images`() {
        assertNull(PageImageType.detect("<html>".toByteArray()))
        assertNull(PageImageType.detect(ByteArray(0)))
    }

    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { index -> values[index].toByte() }
}
