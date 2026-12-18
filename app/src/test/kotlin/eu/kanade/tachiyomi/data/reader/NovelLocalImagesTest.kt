package eu.kanade.tachiyomi.data.reader

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class NovelLocalImagesTest {
    private val root: File = Files.createTempDirectory("novel-images").toFile()
    private val images = NovelLocalImages(root = root)

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `relative paths resolve inside the container and never climb out of it`() {
        assertEquals(
            "OEBPS/Images/a.jpg",
            NovelLocalImages.containerPath(directory = "OEBPS/Text", relative = "../Images/a.jpg"),
        )
        assertEquals(
            "OEBPS/Text/b c.png",
            NovelLocalImages.containerPath(directory = "OEBPS/Text", relative = "./b%20c.png?v=1#top"),
        )
        assertEquals("root.png", NovelLocalImages.containerPath(directory = "OEBPS/Text", relative = "/root.png"))
        assertNull(NovelLocalImages.containerPath(directory = "OEBPS", relative = "../../escape.png"))
    }

    @Test
    fun `downloaded and relative images are copied and remote images are left alone`() {
        val files = mapOf("image_001.jpg" to byteArrayOf(1, 2), "OEBPS/Images/a.png" to byteArrayOf(3))
        val html =
            """<img src="https://example.org/1.jpg" data-novel-local="image_001.jpg">""" +
                """<img data-src="../Images/a.png"><img src="https://example.org/remote.png">""" +
                """<img src="missing.png">"""

        val resolved =
            images.resolve(html = html, chapterId = "c1", documentPath = "OEBPS/Text/s1.xhtml") { path -> files[path] }

        assertEquals(setOf("https://example.org/1.jpg", "../Images/a.png"), resolved.keys)
        assertTrue(resolved.values.all { uri -> uri.startsWith("file://") })
        assertEquals(listOf(1, 2), copied(resolved.getValue("https://example.org/1.jpg")))
        assertEquals(listOf(3), copied(resolved.getValue("../Images/a.png")))
    }

    @Test
    fun `plain text and html without local images copy nothing`() {
        assertEquals(emptyMap<String, String>(), resolve(html = "just text") { null })
        assertEquals(
            emptyMap<String, String>(),
            resolve(html = "<p>x</p><img src=\"https://example.org/a.png\">") { null },
        )
    }

    @Test
    fun `only the most recent chapters keep their copies`() {
        repeat(times = 10) { index ->
            resolve(html = "<img src=\"a.png\">", chapterId = "chapter-$index") { byteArrayOf(1) }
        }

        assertEquals(8, root.listFiles().orEmpty().size)
    }

    private fun resolve(
        html: String,
        chapterId: String = "c1",
        read: (String) -> ByteArray?,
    ): Map<String, String> =
        images.resolve(html = html, chapterId = chapterId, documentPath = "content.html", read = read)

    private fun copied(uri: String): List<Int> = File(uri.removePrefix("file://")).readBytes().map(Byte::toInt)
}
