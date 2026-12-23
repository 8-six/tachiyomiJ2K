package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import eu.kanade.tachiyomi.core.novel.document.ResourceKey
import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.core.ui.components.ImageZoom
import eu.kanade.tachiyomi.core.ui.components.toggled
import eu.kanade.tachiyomi.core.ui.components.transformed
import eu.kanade.tachiyomi.feature.reader.novel.components.shownHeight
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File

class NovelImageTest {
    @TempDir
    lateinit var folder: File

    private fun bytes(write: DataOutputStream.() -> Unit): ByteArray =
        ByteArrayOutputStream().also { out -> DataOutputStream(out).use(write) }.toByteArray()

    private fun read(write: DataOutputStream.() -> Unit) = NovelImageBounds.read(ByteArrayInputStream(bytes(write)))

    private fun DataOutputStream.littleShort(value: Int) {
        writeByte(value and 0xFF)
        writeByte(value shr 8 and 0xFF)
    }

    @Test
    fun `png, gif and webp headers give their size`() {
        assertEquals(
            NovelImageSize(width = 800, height = 1200),
            read {
                write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte()))
                write(ByteArray(12))
                writeInt(800)
                writeInt(1200)
            },
        )
        assertEquals(
            NovelImageSize(width = 320, height = 200),
            read {
                writeBytes("GIF89a")
                littleShort(320)
                littleShort(200)
            },
        )
        assertEquals(
            NovelImageSize(width = 640, height = 480),
            read {
                writeBytes("RIFF")
                writeInt(0)
                writeBytes("WEBPVP8X")
                write(ByteArray(8))
                littleShort(639)
                writeByte(0)
                littleShort(479)
                writeByte(0)
            },
        )
    }

    @Test
    fun `a jpeg is read from its first frame header after other segments`() {
        val jpeg =
            bytes {
                writeShort(0xFFD8)
                writeShort(0xFFE0)
                writeShort(6)
                writeInt(0)
                writeShort(0xFFC2)
                writeShort(11)
                writeByte(8)
                writeShort(900)
                writeShort(1600)
            }

        val file = File(folder, "a.jpg").apply { writeBytes(jpeg) }

        assertEquals(NovelImageSize(width = 1600, height = 900), NovelImageBounds.read(file.path))
    }

    @Test
    fun `other files, short headers and missing files have no size`() {
        assertNull(read { writeBytes("<svg></svg>") })
        assertNull(read { writeBytes("GIF8") })
        assertNull(read { writeShort(0xFFD8) })
        assertNull(NovelImageBounds.read(File(folder, "missing.png").path))
    }

    @Test
    fun `local copies are sized from their files, others from their html`() {
        val png = File(folder, "p.png")

        png.writeBytes(
            bytes {
                write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte()))
                write(ByteArray(12))
                writeInt(10)
                writeInt(20)
            },
        )

        val sources = mutableMapOf<ResourceKey, String>()
        val document =
            NovelChapterParser.parse(
                html =
                    "<p><img src='a.png'></p><p><img src='https://example.org/b.png' width='300' height='100'></p>" +
                        "<p><img src='https://example.org/c.png'></p>",
                localResources = setOf("a.png"),
                registerResource = { key, uri -> sources[key] = if (uri == "a.png") "file://${png.path}" else uri },
            )

        val sizes = imageSizes(document = document, sources = sources).mapKeys { (key, _) -> sources.getValue(key) }

        assertEquals(
            mapOf(
                "file://${png.path}" to NovelImageSize(width = 10, height = 20),
                "https://example.org/b.png" to NovelImageSize(width = 300, height = 100),
            ),
            sizes,
        )
    }

    @Test
    fun `an image keeps its shape, its own width when narrower, and most of a screen at most`() {
        assertEquals(140f, null.shownHeight(lineWidth = 100f, maxHeight = 1_000f, density = 2f))
        assertEquals(50f, NovelImageSize(width = 400, height = 200).shownHeight(100f, maxHeight = 1_000f, density = 2f))
        assertEquals(20f, NovelImageSize(width = 20, height = 10).shownHeight(100f, maxHeight = 1_000f, density = 2f))
        assertEquals(300f, NovelImageSize(width = 10, height = 1_000).shownHeight(100f, maxHeight = 300f, density = 2f))
    }

    @Test
    fun `zooming keeps the point under the fingers and the image edges on screen`() {
        val size = Size(width = 100f, height = 200f)
        val zoomed =
            ImageZoom()
                .transformed(centroid = Offset(x = 75f, y = 100f), pan = Offset.Zero, zoom = 2f, size = size)

        assertEquals(2f, zoomed.scale)
        assertEquals(Offset(x = -25f, y = 0f), zoomed.offset)
        val panned =
            zoomed.transformed(centroid = Offset.Zero, pan = Offset(x = 500f, y = -500f), zoom = 1f, size = size)
        val centre = Offset(x = 50f, y = 100f)

        assertEquals(Offset(x = 50f, y = -100f), panned.offset)
        assertEquals(
            ImageZoom(),
            zoomed.transformed(centroid = centre, pan = Offset.Zero, zoom = 0.1f, size = size),
        )
        assertEquals(5f, zoomed.transformed(centroid = centre, pan = Offset.Zero, zoom = 10f, size = size).scale)
    }

    @Test
    fun `a double tap zooms in on its point and the next one zooms back out`() {
        val size = Size(width = 100f, height = 200f)
        val zoomed = ImageZoom().toggled(at = Offset(x = 50f, y = 150f), size = size)

        assertEquals(2.5f, zoomed.scale)
        assertEquals(Offset(x = 0f, y = -75f), zoomed.offset)
        assertEquals(ImageZoom(), zoomed.toggled(at = Offset(x = 10f, y = 10f), size = size))
    }
}
