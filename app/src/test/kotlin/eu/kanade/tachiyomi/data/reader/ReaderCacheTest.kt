package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.source.model.Page
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReaderCacheTest {
    @Test
    fun `least recently used chapters are evicted from the chapter caches`() {
        val cache = ReaderCache()
        val keys =
            (0 until 5).map { index ->
                ReaderCache.ChapterKey(sourceId = 1L, chapterPath = "/c$index", origin = ContentOrigin.NETWORK)
            }

        keys.forEach { key ->
            cache.putPageList(key, listOf(Page(url = key.chapterPath)))
            cache.putChapterNames(key, listOf(key.chapterPath))
            cache.putNovelText(key, key.chapterPath)
        }

        assertNull(cache.pageList(keys[0]))
        assertNull(cache.chapterNames(keys[0]))
        assertNull(cache.novelText(keys[0]))

        for (key in keys.drop(1)) {
            assertEquals(listOf(key.chapterPath), cache.pageList(key)?.map { it.url })
            assertEquals(listOf(key.chapterPath), cache.chapterNames(key))
            assertEquals(key.chapterPath, cache.novelText(key))
        }
    }

    @Test
    fun `chapter keys separate downloaded and network origins`() {
        val cache = ReaderCache()
        val downloaded = ReaderCache.ChapterKey(1L, "/c1", ContentOrigin.DOWNLOADED)
        val network = ReaderCache.ChapterKey(1L, "/c1", ContentOrigin.NETWORK)

        cache.putChapterNames(downloaded, listOf("001.png"))
        cache.putNovelText(downloaded, "Downloaded")

        assertNull(cache.chapterNames(network))
        assertNull(cache.novelText(network))
        assertEquals(listOf("001.png"), cache.chapterNames(downloaded))
        assertEquals("Downloaded", cache.novelText(downloaded))
    }

    @Test
    fun `novel text cache evicts the oldest chapter past its byte budget`() {
        val cache = ReaderCache()
        val first = ReaderCache.ChapterKey(1L, "/c1", ContentOrigin.NETWORK)
        val second = ReaderCache.ChapterKey(1L, "/c2", ContentOrigin.NETWORK)
        val largeText = "a".repeat(LARGE_NOVEL_CHARS)

        cache.putNovelText(first, largeText)
        cache.putNovelText(second, largeText)

        assertNull(cache.novelText(first))
        assertEquals(largeText, cache.novelText(second))
    }

    @Test
    fun `page bytes cache drops the oldest pages past its entry limit`() {
        val cache = ReaderCache()
        val chapter = ReaderCache.ChapterKey(1L, "/c1", ContentOrigin.NETWORK)
        val keys = (0 until 13).map { index -> ReaderCache.PageKey(chapter = chapter, name = index.toString()) }

        keys.forEach { key -> cache.putPageBytes(key, byteArrayOf(1)) }

        assertNull(cache.pageBytes(keys[0]))

        for (key in keys.drop(1)) {
            assertEquals(1, cache.pageBytes(key)?.size)
        }
    }

    private companion object {
        const val LARGE_NOVEL_CHARS = 9_000_000
    }
}
