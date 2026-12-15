package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.source.model.Page

/**
 * Bounded in-memory cache for remote reader content. A chapter reopened or a page revisited in the current session
 * reuses what the source already returned.
 */
internal class ReaderCache {
    private val pageLists = LinkedHashMap<ChapterKey, List<Page>>(CACHE_INITIAL_CAPACITY, LOAD_FACTOR, true)
    private val novelTexts = LinkedHashMap<ChapterKey, String>(CACHE_INITIAL_CAPACITY, LOAD_FACTOR, true)
    private val pageBytes = LinkedHashMap<PageKey, ByteArray>(CACHE_INITIAL_CAPACITY, LOAD_FACTOR, true)
    private var pageBytesTotal = 0L

    @Synchronized
    fun pageList(key: ChapterKey): List<Page>? = pageLists[key]

    @Synchronized
    fun putPageList(
        key: ChapterKey,
        pages: List<Page>,
    ) {
        pageLists[key] = pages
        trimChapters(pageLists)
    }

    @Synchronized
    fun novelText(key: ChapterKey): String? = novelTexts[key]

    @Synchronized
    fun putNovelText(
        key: ChapterKey,
        text: String,
    ) {
        novelTexts[key] = text
        trimChapters(novelTexts)
    }

    @Synchronized
    fun pageBytes(key: PageKey): ByteArray? = pageBytes[key]

    @Synchronized
    fun putPageBytes(
        key: PageKey,
        bytes: ByteArray,
    ) {
        val previous = pageBytes.put(key, bytes)

        pageBytesTotal += bytes.size.toLong() - (previous?.size ?: 0).toLong()

        val iterator = pageBytes.entries.iterator()

        while (iterator.hasNext() && (pageBytesTotal > MAX_PAGE_BYTES_TOTAL || pageBytes.size > MAX_PAGES_CACHED)) {
            val entry = iterator.next()

            pageBytesTotal -= entry.value.size.toLong()
            iterator.remove()
        }
    }

    private fun <K, V> trimChapters(map: LinkedHashMap<K, V>) {
        while (map.size > MAX_CHAPTERS) {
            val oldest = map.entries.first()

            map.remove(oldest.key)
        }
    }

    data class ChapterKey(
        val sourceId: Long,
        val chapterPath: String,
    )

    data class PageKey(
        val chapter: ChapterKey,
        val name: String,
    )

    private companion object {
        const val CACHE_INITIAL_CAPACITY = 8
        const val LOAD_FACTOR = 0.75f
        const val MAX_CHAPTERS = 4
        const val MAX_PAGES_CACHED = 12
        const val MAX_PAGE_BYTES_TOTAL = 32L * 1024 * 1024
    }
}
