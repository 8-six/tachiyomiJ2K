package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.core.download.DownloadKey
import eu.kanade.tachiyomi.source.model.Page

/**
 * The page objects of the chapters being downloaded, since an extension may need more of a page than its image URL to
 * load it. Only the latest chapters are kept; a chapter is resolved again before each download.
 */
internal class ResolvedPages {
    private val chapters = LinkedHashMap<DownloadKey, List<Page>>()

    @Synchronized
    fun keep(
        key: DownloadKey,
        pages: List<Page>,
    ) {
        chapters.remove(key)
        chapters[key] = pages

        while (chapters.size > MAX_CHAPTERS) chapters.remove(chapters.keys.first())
    }

    /** The page behind an address made by [urlOf]. */
    @Synchronized
    fun find(
        key: DownloadKey,
        url: String,
    ): Page? = url.removePrefix(PREFIX).toIntOrNull()?.let { index -> chapters[key]?.getOrNull(index) }

    companion object {
        private const val PREFIX = "tachi-manga:page:"

        // Far more than download at the same time.
        private const val MAX_CHAPTERS = 32

        fun urlOf(index: Int): String = "$PREFIX$index"
    }
}
