@file:Suppress("OVERRIDE_DEPRECATION") // Source.lang.

package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.graphics.Bitmap
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.test.runTest
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Chapters read before are served from disk by a new process, as J2K's chapter cache did. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // The simulated decoder takes any bytes for an image.
class StoredChaptersTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val manga = FakeMangaSource()
    private val novel = FakeNovelSource()
    private val mangaKey = WorkKey(sourceId = manga.id, path = "/work")
    private val novelKey = WorkKey(sourceId = novel.id, path = "/novel")

    @Test
    fun `a chapter read before opens without the network after the app restarts`() =
        runTest {
            manga.images["/img/1"] = png(width = 2)
            manga.images["/img/2"] = png(width = 3)

            val first = content()

            assertEquals(ChapterContentResult.Ready(listOf("0", "1")), first.pageNames(mangaKey, CHAPTER))
            first.mangaBytes("0")
            first.mangaBytes("1")
            manga.isOnline = false

            val reopened = content()

            assertEquals(ChapterContentResult.Ready(listOf("0", "1")), reopened.pageNames(mangaKey, CHAPTER))
            assertArrayEquals(png(width = 2), ready(reopened.mangaBytes("0")))
            assertArrayEquals(png(width = 3), ready(reopened.mangaBytes("1")))
        }

    @Test
    fun `a stored address that expired is replaced by the chapter's current one`() =
        runTest {
            manga.images["/img/1"] = png(width = 2)
            content().pageNames(mangaKey, CHAPTER)

            manga.images.clear()
            manga.images["/signed-again/1"] = png(width = 5)
            manga.addresses = listOf("/signed-again/1", "/signed-again/2")

            val reopened = content()

            assertArrayEquals(png(width = 5), ready(reopened.mangaBytes("0")))
            assertTrue(reopened.mangaBytes("1") is ChapterContentResult.Failed)
            assertEquals(2, manga.listCalls)
        }

    @Test
    fun `an answer that is not an image is asked for again`() =
        runTest {
            manga.images["/img/1"] = "<html>Too many requests</html>".encodeToByteArray()

            val content = content()

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE),
                content.page(key = mangaKey, chapterPath = CHAPTER, name = "0"),
            )

            manga.images["/img/1"] = png(width = 2)

            assertEquals(2, ready(content.page(key = mangaKey, chapterPath = CHAPTER, name = "0")).width)
        }

    @Test
    fun `a novel chapter read before opens without the network after the app restarts`() =
        runTest {
            content().novelChapter(novelKey, CHAPTER)
            novel.isOnline = false

            assertEquals("Once", ready(content().novelChapter(novelKey, CHAPTER)).text)
        }

    @Test
    fun `incognito leaves no novel text behind`() =
        runTest {
            content(isIncognito = true).novelChapter(novelKey, CHAPTER)
            novel.isOnline = false

            assertTrue(content().novelChapter(novelKey, CHAPTER) is ChapterContentResult.Failed)
        }

    @Test
    fun `clearing the cache counts what it held and leaves nothing to read`() =
        runTest {
            val cache = testReaderDiskCache(application)

            content(cache).novelChapter(novelKey, CHAPTER)
            content(cache).pageNames(mangaKey, CHAPTER)

            assertTrue(cache.size() > 0)
            assertEquals(2, cache.clear())
            assertEquals(0L, cache.size())

            novel.isOnline = false
            assertTrue(content(cache).novelChapter(novelKey, CHAPTER) is ChapterContentResult.Failed)
        }

    private suspend fun RemoteReaderContent.mangaBytes(name: String): ChapterContentResult<ByteArray> =
        pageBytes(key = mangaKey, chapterPath = CHAPTER, name = name)

    private fun content(isIncognito: Boolean = false): RemoteReaderContent =
        content(testReaderDiskCache(application, isIncognito = isIncognito))

    private fun content(stored: ReaderDiskCache): RemoteReaderContent =
        RemoteReaderContent(
            sources = SourceRegistry().apply { replace("test", listOf(manga, novel)) },
            cache = ReaderCache(),
            stored = stored,
            entries = UnstoredSourceEntries,
        )

    private fun <T> ready(result: ChapterContentResult<T>): T =
        when (result) {
            is ChapterContentResult.Ready -> result.content
            is ChapterContentResult.Failed -> throw AssertionError("Expected ready content but got ${result.reason}")
        }

    private fun png(width: Int): ByteArray =
        ByteArrayOutputStream().use { output ->
            Bitmap
                .createBitmap(width, 2, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.PNG, 100, output)
            output.toByteArray()
        }

    private class FakeMangaSource : HttpSource() {
        val images = mutableMapOf<String, ByteArray>()
        var addresses = listOf("/img/1", "/img/2")
        var isOnline = true
        var listCalls = 0
            private set

        override val name = "Manga"
        override val lang = "en"
        override val baseUrl = "https://manga.test"
        override val supportsLatest = false

        override suspend fun getPageList(chapter: SChapter): List<Page> {
            if (!isOnline) throw IOException("offline")

            listCalls += 1

            return addresses.map { address -> Page(imageUrl = address) }
        }

        @Suppress("MissingUseCall") // The response owns the body; the reader closes it.
        override suspend fun getImage(page: Page): Response {
            val bytes = images[page.imageUrl].takeIf { isOnline } ?: throw IOException("gone")

            return Response
                .Builder()
                .request(Request.Builder().url(baseUrl).build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(bytes.toResponseBody())
                .build()
        }
    }

    private class FakeNovelSource :
        Source,
        NovelTextSource {
        var isOnline = true

        override val id = 9_001L
        override val name = "Novel"
        override val lang = "en"
        override val supportsLatest = false

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getChapterText(chapter: SChapter): String =
            if (isOnline) "<p>Once</p>" else throw IOException("offline")
    }

    private companion object {
        const val CHAPTER = "/chapter/1"
    }
}
