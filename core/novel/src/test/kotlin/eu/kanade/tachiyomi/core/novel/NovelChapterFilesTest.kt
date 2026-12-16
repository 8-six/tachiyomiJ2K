package eu.kanade.tachiyomi.core.novel

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelChapterFilesTest {
    private val html =
        listOf(
            "<p>One</p>",
            """<img data-src="/img/a.png" src="data:image/gif;base64,R0lGOD">""",
            "<p>Two</p>",
            """<img src="https://cdn.example.org/b.jpg">""",
            """<img src="https://cdn.example.org/broken.jpg">""",
        ).joinToString("\n")

    @Test
    fun `image urls are absolute and lazy sources win`() {
        assertEquals(
            listOf(
                "https://example.org/img/a.png",
                "https://cdn.example.org/b.jpg",
                "https://cdn.example.org/broken.jpg",
            ),
            NovelChapterFiles.imageUrls(html, "https://example.org/novel/1"),
        )
    }

    @Test
    fun `saved images are marked, failed ones stay online`() =
        runBlocking {
            val saved = mutableListOf<Pair<Int, String>>()
            val result =
                NovelChapterFiles.localizeImages(html, "https://example.org/novel/1") { index, url ->
                    saved += index to url

                    if ("broken" in url) error("404") else "image_00${index + 1}.png"
                }

            assertEquals(3, saved.size)
            assertTrue(result.contains("""src="https://example.org/img/a.png" data-novel-local="image_001.png""""))
            assertTrue(result.contains("""data-novel-local="image_002.png""""))
            assertFalse(result.contains("data-src"))
            assertEquals(2, Regex("data-novel-local").findAll(result).count())
            assertTrue(result.contains("<p>One</p>"))
        }

    @Test
    fun `local images resolve to their files and missing ones stay online`() =
        runBlocking {
            val stored =
                NovelChapterFiles.localizeImages(html, "https://example.org/") { index, _ -> "image_$index.png" }

            val resolved =
                NovelChapterFiles.resolveLocalImages(stored) { name ->
                    if (name == "image_0.png") "file:///data/image_0.png" else null
                }

            assertTrue(resolved.contains("""src="file:///data/image_0.png""""))
            assertTrue(resolved.contains("""src="https://cdn.example.org/b.jpg""""))
        }

    @Test
    fun `plain text is kept as is`() =
        runBlocking {
            val text = "Line one\nLine two"

            assertEquals(text, NovelChapterFiles.localizeImages(text, null) { _, _ -> "x" })
            assertEquals(text, NovelChapterFiles.resolveLocalImages(text) { "x" })
            assertEquals(emptyList<String>(), NovelChapterFiles.imageUrls(text, null))
        }
}
