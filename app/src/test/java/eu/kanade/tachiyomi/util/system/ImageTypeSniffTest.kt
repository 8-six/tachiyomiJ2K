package eu.kanade.tachiyomi.util.system

import eu.kanade.tachiyomi.util.system.ImageUtil.ImageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream

// 8SIX -->
class ImageTypeSniffTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private fun ascii(text: String) = text.toByteArray(Charsets.US_ASCII)

    private fun int(value: Int) = bytes(value ushr 24, value ushr 16 and 0xFF, value ushr 8 and 0xFF, value and 0xFF)

    private fun ftyp(
        major: String,
        vararg compatible: String,
    ): ByteArray {
        val size = 16 + compatible.size * 4
        return int(size) + ascii("ftyp") + ascii(major) + int(0) + compatible.fold(ByteArray(0)) { acc, it -> acc + ascii(it) }
    }

    @Test
    fun `common formats are found from their signature`() {
        assertEquals(ImageType.JPEG, ImageUtil.imageTypeOf(bytes(0xFF, 0xD8, 0xFF, 0xE0)))
        assertEquals(ImageType.PNG, ImageUtil.imageTypeOf(bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A)))
        assertEquals(ImageType.GIF, ImageUtil.imageTypeOf(ascii("GIF89a")))
        assertEquals(ImageType.WEBP, ImageUtil.imageTypeOf(ascii("RIFF") + int(0) + ascii("WEBPVP8 ")))
        assertEquals(ImageType.JXL, ImageUtil.imageTypeOf(bytes(0xFF, 0x0A, 0x00)))
        assertEquals(ImageType.JXL, ImageUtil.imageTypeOf(int(12) + ascii("JXL ") + bytes(0x0D, 0x0A, 0x87, 0x0A)))
        assertEquals(ImageType.JP2, ImageUtil.imageTypeOf(int(12) + ascii("jP  ") + bytes(0x0D, 0x0A, 0x87, 0x0A)))
        assertNull(ImageUtil.imageTypeOf(ascii("<html>")))
        assertNull(ImageUtil.imageTypeOf(ByteArray(0)))
    }

    @Test
    fun `iso media brands tell avif from heif`() {
        assertEquals(ImageType.AVIF, ImageUtil.imageTypeOf(ftyp("avif", "mif1", "miaf")))
        assertEquals(ImageType.AVIF, ImageUtil.imageTypeOf(ftyp("mif1", "avif")))
        assertEquals(ImageType.HEIF, ImageUtil.imageTypeOf(ftyp("heic", "mif1")))
        assertEquals(ImageType.HEIF, ImageUtil.imageTypeOf(ftyp("mif1", "heic")))
        assertNull(ImageUtil.imageTypeOf(ftyp("isom", "mp41")))
    }

    @Test
    fun `animated webp is told from its extended header`() {
        val animated = ascii("RIFF") + int(0) + ascii("WEBPVP8X") + int(10) + bytes(0x02, 0, 0, 0)
        val still = ascii("RIFF") + int(0) + ascii("WEBPVP8X") + int(10) + bytes(0x10, 0, 0, 0)
        assertTrue(ImageUtil.isAnimatedWebp(animated))
        assertFalse(ImageUtil.isAnimatedWebp(still))
        assertFalse(ImageUtil.isAnimatedWebp(ascii("RIFF") + int(0) + ascii("WEBPVP8 ") + int(10) + bytes(0x02)))
    }

    @Test
    fun `finding the type leaves the stream where it was`() {
        val data = bytes(0x89, 0x50, 0x4E, 0x47) + ByteArray(200) { 7 }
        val stream = BufferedInputStream(ByteArrayInputStream(data))
        assertEquals(ImageType.PNG, ImageUtil.findImageType(stream))
        assertEquals(0x89, stream.read())
    }
}
// 8SIX <--
