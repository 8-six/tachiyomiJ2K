package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.TrackTestClients
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ImageDimensionsTest {
    private val server = MockWebServer()

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `the size of a png`() {
        assertEquals(960 to 1246, ImageDimensions.parse(png(width = 960, height = 1246)))
    }

    @Test
    fun `jpeg after its other segments`() {
        assertEquals(690 to 1000, ImageDimensions.parse(jpeg(width = 690, height = 1000)))
        // A large EXIF segment and a Huffman table come before the frame.
        assertEquals(
            690 to 1000,
            ImageDimensions
                .parse(
                    jpeg(
                        width = 690,
                        height = 1000,
                        before = zeroSegment(marker = 0xE1, length = 3000) + zeroSegment(marker = 0xC4, length = 20),
                    ),
                ),
        )
    }

    @Test
    fun `jpeg with padding and standalone markers before the frame`() {
        val before = bytes(0xFF, 0xFF, 0xD0) + bytes(0xFF, 0x01)

        assertEquals(300 to 200, ImageDimensions.parse(jpeg(width = 300, height = 200, before = before)))
    }

    @Test
    fun `progressive jpeg`() {
        assertEquals(800 to 1200, ImageDimensions.parse(jpeg(width = 800, height = 1200, frame = 0xC2)))
    }

    @Test
    fun `jpeg is read even if it is cut off after the frame`() {
        val image = jpeg(width = 690, height = 1000) + ByteArray(10_000)

        assertEquals(690 to 1000, ImageDimensions.parse(image.copyOf(200)))
    }

    @Test
    fun `the size of a gif`() {
        val gif = bytes('G'.code, 'I'.code, 'F'.code, '8'.code, '9'.code, 'a'.code, 0x2C, 0x01, 0x90, 0x01, 0, 0)

        assertEquals(300 to 400, ImageDimensions.parse(gif))
    }

    @Test
    fun `the kinds of webp`() {
        // Lossy 640x480: tag, start code, sizes.
        val lossy = riff("VP8 ", bytes(0, 0, 0, 0x9D, 0x01, 0x2A, 0x80, 0x02, 0xE0, 0x01) + ByteArray(8))

        assertEquals(640 to 480, ImageDimensions.parse(lossy))

        // Lossless 640x480, stored as 639 and 479.
        val bits = 639 or (479 shl 14)
        val lossless =
            riff(
                "VP8L",
                bytes(0x2F, bits and 0xFF, bits shr 8 and 0xFF, bits shr 16 and 0xFF, bits shr 24 and 0xFF) +
                    ByteArray(8),
            )

        assertEquals(640 to 480, ImageDimensions.parse(lossless))

        // Extended 1000x1500, stored as 999 and 1499.
        val extended =
            riff("VP8X", bytes(0, 0, 0, 0, 999 and 0xFF, 999 shr 8, 0, 1499 and 0xFF, 1499 shr 8, 0) + ByteArray(4))

        assertEquals(1000 to 1500, ImageDimensions.parse(extended))
    }

    @Test
    fun `webp with a wrong start code or signature isn't read`() {
        val wrongStartCode = bytes(0, 0, 0, 0x9D, 0x01, 0x2B, 0x80, 0x02, 0xE0, 0x01) + ByteArray(8)

        assertNull(ImageDimensions.parse(riff("VP8 ", wrongStartCode)))
        assertNull(ImageDimensions.parse(riff("VP8L", bytes(0x2E, 0, 0, 0, 0) + ByteArray(8))))
        assertNull(ImageDimensions.parse(riff("ALPH", ByteArray(14))))
    }

    @Test
    fun `truncated images`() {
        assertNull(ImageDimensions.parse(png(width = 960, height = 1246).copyOf(23)))
        assertNull(
            ImageDimensions
                .parse(
                    jpeg(width = 690, height = 1000, before = zeroSegment(marker = 0xE1, length = 3000)).copyOf(1000),
                ),
        )
        assertNull(ImageDimensions.parse(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 4, 0, 0)))
        assertNull(ImageDimensions.parse(bytes('G'.code, 'I'.code, 'F'.code, '8'.code, '9'.code, 'a'.code, 0x2C)))
        assertNull(ImageDimensions.parse(riff("VP8X", ByteArray(4))))
    }

    @Test
    fun `things that aren't images, or have no size`() {
        assertNull(ImageDimensions.parse(ByteArray(0)))
        assertNull(ImageDimensions.parse("<html>this is not an image at all</html>".toByteArray()))
        assertNull(ImageDimensions.parse(png(width = 0, height = 100)))
        // A width with the high bit set doesn't fit a size.
        assertNull(ImageDimensions.parse(png(width = -1, height = 100)))
    }

    @Test
    fun `measure asks for the start of the image only`() =
        runTest {
            server.enqueue(image(png(width = 960, height = 1246), code = 206))

            val size =
                ImageDimensions.measure(client = client(), url = server.url("/cover.png").toString(), syncId = 12)
            val request = server.takeRequest()

            assertEquals(960 to 1246, size)
            assertEquals("bytes=0-65535", request.headers["Range"])
        }

    @Test
    fun `measure takes only the start of a server that sends the whole image`() =
        runTest {
            server.enqueue(image(jpeg(width = 690, height = 1000) + ByteArray(200_000)))

            val size =
                ImageDimensions.measure(client = client(), url = server.url("/cover.jpg").toString(), syncId = 11)

            assertEquals(690 to 1000, size)
        }

    @Test
    fun `measure is null when the image can't be loaded or read`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(404).build())
            server.enqueue(image("not an image".toByteArray()))

            assertNull(ImageDimensions.measure(client = client(), url = server.url("/missing").toString(), syncId = 2))
            assertNull(ImageDimensions.measure(client = client(), url = server.url("/text").toString(), syncId = 2))
            assertNull(ImageDimensions.measure(client = client(), url = "not a url", syncId = 2))
        }

    private fun client() = TrackTestClients.client()

    @Suppress("MissingUseCall") // The buffer is the response body, which the server reads and closes.
    private fun image(
        body: ByteArray,
        code: Int = 200,
    ): MockResponse =
        MockResponse
            .Builder()
            .code(code)
            .body(Buffer().write(body))
            .build()

    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private fun beU16(value: Int) = bytes(value shr 8, value)

    private fun beU32(value: Int) = bytes(value shr 24, value shr 16, value shr 8, value)

    private fun png(
        width: Int,
        height: Int,
    ): ByteArray =
        bytes(0x89, 'P'.code, 'N'.code, 'G'.code, 0x0D, 0x0A, 0x1A, 0x0A) +
            beU32(13) +
            "IHDR".toByteArray() +
            beU32(width) +
            beU32(height) +
            bytes(8, 6, 0, 0, 0)

    private fun zeroSegment(
        marker: Int,
        length: Int,
    ): ByteArray = bytes(0xFF, marker) + beU16(length) + ByteArray(length - 2)

    private fun jpeg(
        width: Int,
        height: Int,
        before: ByteArray = ByteArray(0),
        frame: Int = 0xC0,
    ): ByteArray =
        bytes(0xFF, 0xD8) +
            zeroSegment(marker = 0xE0, length = 16) +
            before +
            bytes(0xFF, frame) +
            beU16(17) +
            bytes(8) +
            beU16(height) +
            beU16(width) +
            ByteArray(10)

    private fun riff(
        chunk: String,
        body: ByteArray,
    ): ByteArray =
        "RIFF".toByteArray() + bytes(0, 0, 0, 0) + "WEBP".toByteArray() + chunk.toByteArray() + bytes(0, 0, 0, 0) + body
}
