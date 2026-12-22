package eu.kanade.tachiyomi.novel.document

import eu.kanade.tachiyomi.novel.epub.NovelCss
import eu.kanade.tachiyomi.novel.runtime.NovelPluginApi
import eu.kanade.tachiyomi.novel.runtime.NovelPluginException
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import okhttp3.Headers.Companion.headersOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelDocumentSourceTest {
    private val key = ChapterKey(42, "/book", "/book/chapter")
    private val chapter = SChapter.create().apply { url = key.chapterPath }
    private val options = ChapterLoadOptions()
    private val base = "https://test.invalid/book/chapter"

    @Test
    fun `plugin styles apply to transformed HTML without replacing raw cache`() =
        runBlocking {
            val raw = ChapterHtml("<main><section><p class='ad' style='display:block'>Ad</p><p>Before</p></section></main>", base)
            val css = NovelCss.parse("main section > .ad { display: none !important } section { background-color: #123; color: white }")
            val styled = HtmlDocumentSource(key, pluginCss = css, transform = { it.replace("Before", "After") }) { raw }
            val result = styled.loadChapter(chapter, options) as NovelChapterResult.Ready
            assertEquals("After", result.document.text.trim())
            assertEquals(
                0xFF112233.toInt(),
                result.document.blocks
                    .single()
                    .style.box.background,
            )
            assertEquals(
                0xFFFFFFFF.toInt(),
                result.document.blocks
                    .single()
                    .style.box.foreground,
            )
            assertEquals(raw, result.snapshot)

            val broken = HtmlDocumentSource(key, pluginCss = css, transform = { "" }) { raw }
            val fallback = broken.loadChapter(chapter, options) as NovelChapterResult.Ready
            assertEquals("Before", fallback.document.text.trim())
            assertEquals(listOf(ChapterWarning.SCRIPT_FAILED), fallback.warnings)
        }

    @Test
    fun `links and footnotes retain their chapter offsets`() =
        runBlocking {
            val provider = source("<p>Read <a href='#n'>note</a>.</p><p id='n' role='doc-footnote'>The note</p>")
            val document = (provider.loadChapter(chapter, options) as NovelChapterResult.Ready).document
            val start = document.text.indexOf("note")
            assertEquals(LinkTarget.Anchor("n"), document.linkAt(start))
            assertEquals(listOf("note" to LinkTarget.Anchor("n")), document.linksIn(start, start + 4))
            assertEquals("The note", document.footnotes["n"])
            assertEquals(document.text.indexOf("The note"), document.anchors["n"])
        }

    private fun source(
        html: String,
        local: Set<String> = emptySet(),
    ) = HtmlDocumentSource(key) { ChapterHtml(html, base, local) }

    @Test
    fun `plugin chapter accepts only JSON strings`() =
        runBlocking {
            for (value in listOf(JsonNull, JsonPrimitive(true), JsonPrimitive(42), buildJsonArray {}, buildJsonObject {})) {
                val result = runCatching { NovelPluginApi { _, _ -> value }.parseChapter(chapter.url) }
                assertTrue(result.exceptionOrNull() is InvalidChapterResponse)
            }
            assertEquals("<p>Text</p>", NovelPluginApi { _, _ -> JsonPrimitive("<p>Text</p>") }.parseChapter(chapter.url))
        }

    @Test
    fun `distinguishes empty markup invalid markup challenge removal and images`() =
        runBlocking {
            val failures =
                mapOf(
                    "" to ChapterFailureKind.EMPTY,
                    "<p>&nbsp;</p><hr><p hidden>Hidden</p>" to ChapterFailureKind.INVALID,
                    "<title>Just a moment...</title><form id='challenge-form'>Check</form>" to ChapterFailureKind.CHALLENGE,
                    "<h1>404 Not Found</h1>" to ChapterFailureKind.REMOVED,
                    "<p><img src='file:///private/path'></p>" to ChapterFailureKind.INVALID,
                    "<p><img src='https://test.invalid/pixel.png' width='1'></p>" to ChapterFailureKind.INVALID,
                )
            for ((html, kind) in failures) {
                assertEquals(kind, (source(html).loadChapter(chapter, options) as NovelChapterResult.Failed).failure.kind)
            }
            val provider = source("<p><img src='image.jpg' alt='Map' width='200'></p>")
            val ready = provider.loadChapter(chapter, options) as NovelChapterResult.Ready
            val image = ready.document.blocks.single() as NovelImageBlock
            assertEquals(
                "https://test.invalid/book/image.jpg",
                (provider.loadResource(image.resource) as NovelResourceResult.Reference).uri,
            )
            assertEquals(
                BoxStyle(width = 200),
                ready.document.resources
                    .getValue(image.resource)
                    .size,
            )
            assertTrue(source("<p>In chapter 404, the hero was challenged.</p>").loadChapter(chapter, options) is NovelChapterResult.Ready)
        }

    @Test
    fun `resource references belong to the provider and credentials stay on the source origin`() =
        runBlocking {
            val headers = headersOf("Authorization", "test-fixture")
            val local = "file:///granted/image.jpg"
            val provider =
                HtmlDocumentSource(key, headers) {
                    ChapterHtml("<img src='/a.jpg'><img src='https://other.invalid/a.jpg'><img src='$local'>", base, setOf(local))
                }
            val ready = provider.loadChapter(chapter, options) as NovelChapterResult.Ready
            val (same, other, disk) = ready.document.blocks.filterIsInstance<NovelImageBlock>()
            assertEquals(headers, (provider.loadResource(same.resource) as NovelResourceResult.Reference).headers)
            assertNull((provider.loadResource(other.resource) as NovelResourceResult.Reference).headers)
            assertEquals(local, (provider.loadResource(disk.resource) as NovelResourceResult.Reference).uri)
            assertFalse(ready.document.toString().contains(local))
            assertEquals(NovelResourceResult.Missing, source("other chapter").loadResource(same.resource))
        }

    @Test
    fun `invalid cache is removed and only validated responses are cached`() =
        runBlocking {
            val invalidated = mutableListOf<String>()
            val cached = mutableListOf<String>()
            val bad = "<p hidden>Invisible</p>"
            val repo =
                NovelDocumentRepository(
                    online = source("<p>Readable</p>"),
                    cached = { ChapterHtml(bad, base) },
                    cache = { cached += it },
                    invalidate = { invalidated += it },
                )
            val loaded = repo.load(chapter) { source(it.html) }.result as NovelChapterResult.Ready
            assertEquals("Readable", loaded.document.text)
            assertEquals(listOf(bad), invalidated)
            assertEquals(listOf("<p>Readable</p>"), cached)
            val broken = NovelDocumentRepository(online = source("<hr>"), cache = { error("An invalid chapter was cached") })
            assertTrue(broken.load(chapter) { error("No cached entry") }.result is NovelChapterResult.Failed)
        }

    @Test
    fun `force reload bypasses cache and retains a valid downloaded chapter on failure`() =
        runBlocking {
            val reload = ChapterLoadOptions(ChapterLoadPurpose.RELOAD)
            val downloaded = source("<p>Offline chapter</p>")
            val api = HtmlDocumentSource(key) { throw NovelPluginException("Unavailable", status = 404) }
            val repo =
                NovelDocumentRepository(
                    online = api,
                    downloaded = downloaded,
                    cached = { error("The cached chapter must not be read") },
                    cache = { error("The failure must not be published") },
                )
            val result = repo.load(chapter, reload) { error("No cached entry") }.result as NovelChapterResult.Ready
            assertEquals("Offline chapter", result.document.text)
            assertEquals(listOf(ChapterWarning.RELOAD_FAILED), result.warnings)
            val fresh =
                NovelDocumentRepository(online = source("New version"), downloaded = downloaded, cached = { error("Cache was read") })
            assertEquals(
                "New version",
                (fresh.load(chapter, reload) { error("Cache was read") }.result as NovelChapterResult.Ready).document.text,
            )
        }

    @Test
    fun `failure retains its cause but cancellation propagates`() =
        runBlocking {
            val failure = NovelPluginException("Verify", code = NovelPluginException.CLOUDFLARE, status = 403)
            val result = HtmlDocumentSource(key) { throw failure }.loadChapter(chapter, options) as NovelChapterResult.Failed
            assertEquals(ChapterFailure(ChapterFailureKind.CHALLENGE, failure), result.failure)
            val cancelled = NovelDocumentRepository(online = HtmlDocumentSource(key) { throw CancellationException("closed") })
            val resultOfClose = runCatching { cancelled.load(chapter) { error("No cache") } }
            assertTrue(resultOfClose.exceptionOrNull() is CancellationException)
        }
}
