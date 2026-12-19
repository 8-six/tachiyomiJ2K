package eu.kanade.tachiyomi.core.novel.document

import eu.kanade.tachiyomi.core.novel.epub.NovelCss
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Headers.Companion.headersOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class NovelDocumentSourceTest {
    private val key = ChapterKey(sourceId = 42, novelPath = "/book", chapterPath = "/book/chapter")
    private val chapter = NovelChapterRef(url = key.chapterPath, name = "Chapter")

    @Suppress("InjectDispatcher") // Every stage runs inline so the tests stay deterministic.
    private val io = Dispatchers.Unconfined
    private val options = ChapterLoadOptions()
    private val base = "https://test.invalid/book/chapter"

    @Test
    fun `plugin styles apply to transformed HTML without replacing raw cache`() =
        runBlocking {
            val raw =
                ChapterHtml(
                    html = "<main><section><p class='ad' style='display:block'>Ad</p><p>Before</p></section></main>",
                    baseUrl = base,
                )
            val css =
                NovelCss
                    .parse(
                        "main section > .ad { display: none !important } " +
                            "section { background-color: #123; color: white }",
                    )
            val styled =
                HtmlDocumentSource(
                    key = key,
                    ioDispatcher = io,
                    parseDispatcher = io,
                    pluginCss = css,
                    transform = { it.replace(oldValue = "Before", newValue = "After") },
                ) { raw }

            val result = styled.loadChapter(chapter, options) as NovelChapterResult.Ready

            val block = result.document.blocks.single()

            assertEquals("After", result.document.text.trim())
            assertEquals(0xFF112233.toInt(), block.style.box.background)
            assertEquals(0xFFFFFFFF.toInt(), block.style.box.foreground)
            assertEquals(raw, result.snapshot)

            val broken =
                HtmlDocumentSource(
                    key = key,
                    ioDispatcher = io,
                    parseDispatcher = io,
                    pluginCss = css,
                    transform = { "" },
                ) { raw }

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
    ) = HtmlDocumentSource(key, io, io) { ChapterHtml(html, base, local) }

    @Test
    fun `distinguishes empty markup invalid markup challenge removal and images`() =
        runBlocking {
            val failures =
                mapOf(
                    "" to ChapterFailureKind.EMPTY,
                    "<p>&nbsp;</p><hr><p hidden>Hidden</p>" to ChapterFailureKind.INVALID,
                    "<title>Just a moment...</title><form id='challenge-form'>Check</form>" to
                        ChapterFailureKind.CHALLENGE,
                    "<h1>404 Not Found</h1>" to ChapterFailureKind.REMOVED,
                    "<p><img src='file:///private/path'></p>" to ChapterFailureKind.INVALID,
                    "<p><img src='https://test.invalid/pixel.png' width='1'></p>" to ChapterFailureKind.INVALID,
                )

            for ((html, kind) in failures) {
                assertEquals(
                    kind,
                    (source(html).loadChapter(chapter, options) as NovelChapterResult.Failed).failure.kind,
                )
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
            val mention = source("<p>In chapter 404, the hero was challenged.</p>").loadChapter(chapter, options)

            assertTrue(mention is NovelChapterResult.Ready)
        }

    @Test
    fun `resource references belong to the provider and credentials stay on the source origin`() =
        runBlocking {
            val headers = headersOf("Authorization", "test-fixture")
            val local = "file:///granted/image.jpg"
            val provider =
                HtmlDocumentSource(key = key, ioDispatcher = io, parseDispatcher = io, imageHeaders = headers) {
                    ChapterHtml(
                        html = "<img src='/a.jpg'><img src='https://other.invalid/a.jpg'><img src='$local'>",
                        baseUrl = base,
                        localResources = setOf(local),
                    )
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
                    ioDispatcher = io,
                    online = source("<p>Readable</p>"),
                    cached = { ChapterHtml(html = bad, baseUrl = base) },
                    cache = { cached += it },
                    invalidate = { invalidated += it },
                )
            val loaded = repo.load(chapter) { source(it.html) }.result as NovelChapterResult.Ready

            assertEquals("Readable", loaded.document.text)
            assertEquals(listOf(bad), invalidated)
            assertEquals(listOf("<p>Readable</p>"), cached)
            val broken =
                NovelDocumentRepository(io, online = source("<hr>"), cache = { error("An invalid chapter was cached") })

            assertTrue(broken.load(chapter) { error("No cached entry") }.result is NovelChapterResult.Failed)
        }

    @Test
    fun `force reload bypasses cache and retains a valid downloaded chapter on failure`() =
        runBlocking {
            val reload = ChapterLoadOptions(ChapterLoadPurpose.RELOAD)
            val downloaded = source("<p>Offline chapter</p>")
            val api =
                HtmlDocumentSource(key, io, io) {
                    throw NovelSourceException(NovelSourceException.Reason.OTHER, status = 404, message = "Unavailable")
                }

            val repo =
                NovelDocumentRepository(
                    ioDispatcher = io,
                    online = api,
                    downloaded = downloaded,
                    cached = { error("The cached chapter must not be read") },
                    cache = { error("The failure must not be published") },
                )
            val result = repo.load(chapter, reload) { error("No cached entry") }.result as NovelChapterResult.Ready

            assertEquals("Offline chapter", result.document.text)
            assertEquals(listOf(ChapterWarning.RELOAD_FAILED), result.warnings)
            val fresh =
                NovelDocumentRepository(
                    ioDispatcher = io,
                    online = source("New version"),
                    downloaded = downloaded,
                    cached = { error("Cache was read") },
                )

            val reloaded = fresh.load(chapter, reload) { error("Cache was read") }.result as NovelChapterResult.Ready

            assertEquals("New version", reloaded.document.text)
        }

    @Test
    fun `failure retains its cause but cancellation propagates`() =
        runBlocking<Unit> {
            val failure = NovelSourceException(NovelSourceException.Reason.CHALLENGE, status = 403, message = "Verify")
            val result =
                HtmlDocumentSource(key, io, io) {
                    throw failure
                }.loadChapter(chapter, options) as NovelChapterResult.Failed

            assertEquals(ChapterFailure(ChapterFailureKind.CHALLENGE, failure), result.failure)
            val cancelled =
                NovelDocumentRepository(
                    ioDispatcher = io,
                    online = HtmlDocumentSource(key, io, io) { throw CancellationException("closed") },
                )

            assertThrows<CancellationException> { cancelled.load(chapter) { error("No cache") } }
        }
}
