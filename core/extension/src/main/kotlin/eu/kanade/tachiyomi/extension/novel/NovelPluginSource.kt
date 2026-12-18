@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION") // Source.lang is the member that sets the language of a source.

package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelChapterItem
import eu.kanade.tachiyomi.novel.plugins.NovelDates
import eu.kanade.tachiyomi.novel.plugins.NovelItem
import eu.kanade.tachiyomi.novel.plugins.NovelPluginApi
import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import eu.kanade.tachiyomi.novel.plugins.NovelRuntimePool
import eu.kanade.tachiyomi.novel.plugins.SourceNovel
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.security.MessageDigest
import java.util.Locale

/**
 * An LNReader plugin as a [Source]. Entries and chapters keep the plugin's own paths as `url`, as LNReader does, so
 * library entries survive a change of the plugin's domain. The chapter is text: read it with [getChapterText];
 * [getPageList] returns one page that carries the chapter path.
 *
 * The plugin's filters are [getFilterList]: a search with an empty query browses with them, as LNReader does, and a
 * search with a query ignores them, since LNReader's `searchNovels` takes none. [chapterScript] runs the plugin's
 * reader script on each chapter. Not mapped to [Source]: plugin settings, `resolveUrl`, and the plugin's CSS.
 *
 * [lang] is an ISO language code. The plugin metadata has none: the host reads it from the repository index.
 */
@Suppress("TooManyFunctions") // One function per Source member, plus the mapping of plugin items.
class NovelPluginSource(
    private val meta: NovelPluginMeta,
    override val lang: String,
    private val pool: NovelRuntimePool,
    private val chapterScript: NovelChapterScript? = null,
) : Source,
    NovelTextSource {
    override val id: Long = sourceIdOf(meta.id)
    override val name: String = meta.name.ifBlank { meta.id }
    override val supportsLatest: Boolean = true

    /** The plugin's own id, which keys its storage. */
    val pluginId: String
        get() = meta.id

    /** The plugin's site, the only origin whose web storage a WebView session may save for it. */
    val site: String
        get() = meta.site

    override fun getFilterList(): FilterList = NovelPluginFilters.filterList(meta.filters)

    override suspend fun getPopularManga(page: Int): MangasPage =
        withPlugin { api -> api.popularNovels(page, showLatestNovels = false).toPage() }

    override suspend fun getLatestUpdates(page: Int): MangasPage =
        withPlugin { api -> api.popularNovels(page, showLatestNovels = true).toPage() }

    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage =
        withPlugin { api ->
            when {
                query.isBlank() -> api.popularNovels(page, filters = NovelPluginFilters.values(filters)).toPage()
                meta.has("searchNovels") -> api.searchNovels(query.trim(), page).toPage()
                else -> MangasPage(emptyList(), false)
            }
        }

    override suspend fun getMangaDetails(manga: SManga): SManga = novel(manga.url).toSManga(manga.url)

    override suspend fun getChapterList(manga: SManga): List<SChapter> = chaptersOf(manga.url, novel(manga.url))

    // A library update asks for the details and the chapters at once: one parseNovel call serves both.
    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        if (!fetchDetails && !fetchChapters) return SMangaUpdate(manga = manga, chapters = chapters, related = null)

        val novel = novel(manga.url)

        return SMangaUpdate(
            manga = if (fetchDetails) novel.toSManga(manga.url) else manga,
            chapters = if (fetchChapters) chaptersOf(manga.url, novel) else chapters,
            related = null,
        )
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> = listOf(Page(0, chapter.url))

    override suspend fun getChapterText(chapter: SChapter): String {
        val html = withPlugin { api -> api.parseChapter(chapter.url) }

        return chapterScript?.apply(pluginId = meta.id, html = html) ?: html
    }

    private suspend fun <T> withPlugin(block: suspend (NovelPluginApi) -> T): T =
        pool.use(meta.id) { context -> block(NovelPluginApi { method, args -> context.call(method, args) }) }

    private suspend fun novel(path: String): SourceNovel = withPlugin { api -> api.parseNovel(path) }

    private suspend fun chaptersOf(
        path: String,
        novel: SourceNovel,
    ): List<SChapter> {
        val firstExtraPage = if (novel.chapters.isEmpty()) 1 else 2
        val pageNumbers = extraPageNumbers(novel.totalPages ?: 0, firstExtraPage)
        val chapters =
            if (!pageNumbers.isEmpty() && meta.has("parsePage")) {
                novel.chapters + extraPages(path, pageNumbers)
            } else {
                novel.chapters
            }

        // Plugins list chapters oldest first and the app keeps the newest first.
        return chapters
            .distinctBy { chapter -> chapter.path }
            .mapIndexed { index, item -> item.toSChapter(index) }
            .reversed()
    }

    private suspend fun extraPages(
        path: String,
        pages: IntRange,
    ): List<NovelChapterItem> {
        val limit = Semaphore(PAGE_PARALLELISM)

        val requests =
            pages.map { page ->
                suspend { limit.withPermit { withPlugin { api -> api.parsePage(path, page.toString()) }.chapters } }
            }

        return coroutineScope { requests.map { request -> async { request() } }.awaitAll().flatten() }
    }

    private fun List<NovelItem>.toPage(): MangasPage = MangasPage(map { item -> item.toSManga() }, isNotEmpty())

    private fun NovelItem.toSManga(): SManga {
        val entry = SManga.create()

        entry.url = path
        entry.title = name
        entry.thumbnail_url = cover?.let { coverUrl(url = it, site = meta.site) }

        return entry
    }

    private fun SourceNovel.toSManga(path: String): SManga {
        val entry = SManga.create()

        entry.url = path
        entry.title = name
        entry.author = author
        entry.artist = artist
        entry.description = description()
        entry.genre = genreList()
        entry.status = statusOf(status)
        entry.thumbnail_url = cover?.let { coverUrl(url = it, site = meta.site) }
        entry.initialized = true

        return entry
    }

    private fun SourceNovel.description(): String? {
        val rating = rating?.let { value -> "★ %.1f".format(Locale.ROOT, value) }

        return listOfNotNull(summary.orEmpty().trim().ifEmpty { null }, rating)
            .joinToString("\n\n")
            .ifEmpty { null }
    }

    private fun SourceNovel.genreList(): String? =
        genres
            .orEmpty()
            .split(',')
            .map(String::trim)
            .filter(String::isNotEmpty)
            .joinToString()
            .ifEmpty { null }

    private fun NovelChapterItem.toSChapter(index: Int): SChapter {
        val chapter = SChapter.create()

        chapter.url = path
        chapter.name = name.ifBlank { "Chapter ${index + 1}" }
        chapter.date_upload = NovelDates.parse(releaseTime)
        chapter.chapter_number = chapterNumber?.toFloat() ?: UNKNOWN_CHAPTER_NUMBER
        chapter.scanlator = scanlatorText()

        return chapter
    }

    companion object {
        private const val PAGE_PARALLELISM = 3
        private val SAFE_COVER_SCHEMES = listOf("http://", "https://", "data:")
        private const val MAX_PAGES = 1_000
        private const val UNKNOWN_CHAPTER_NUMBER = -1f
        private const val ID_BYTES = 8
        private const val BYTE_BITS = 8
        private const val BYTE_MASK = 0xff

        /** The plugin states [totalPages], so it is bounded: a plugin must not queue billions of calls. */
        internal fun extraPageNumbers(
            totalPages: Int,
            firstExtraPage: Int,
        ): IntRange = firstExtraPage..minOf(a = totalPages, b = MAX_PAGES)

        /** Same value as the J2K app: the first 8 bytes of the MD5 of `lnreader/<plugin id>`, sign bit cleared. */
        fun sourceIdOf(pluginId: String): Long {
            val bytes = MessageDigest.getInstance("MD5").digest("lnreader/$pluginId".toByteArray())
            val id =
                (0..<ID_BYTES).fold(0L) { acc, i -> acc shl BYTE_BITS or (bytes[i].toLong() and BYTE_MASK.toLong()) }

            return id and Long.MAX_VALUE
        }

        fun statusOf(status: String?): Int =
            when (status.orEmpty().trim().lowercase()) {
                "ongoing" -> SManga.ONGOING
                "completed" -> SManga.COMPLETED
                "licensed" -> SManga.LICENSED
                "publishing finished" -> SManga.PUBLISHING_FINISHED
                "cancelled" -> SManga.CANCELLED
                "on hiatus" -> SManga.ON_HIATUS
                else -> SManga.UNKNOWN
            }

        /**
         * A cover the image loader may fetch: only http, https and data URLs. A plugin controls this value, and
         * `file://` or `content://` would let it make the app read local files or other apps' providers.
         */
        internal fun coverUrl(
            url: String,
            site: String,
        ): String? {
            val resolved =
                when {
                    url.startsWith("data:", ignoreCase = true) -> url
                    isAbsolute(url) -> if (url.startsWith("//")) "https:$url" else url
                    else -> join(base = site, path = url)
                }

            return resolved.takeIf { SAFE_COVER_SCHEMES.any { scheme -> it.startsWith(scheme, ignoreCase = true) } }
        }

        /** LNReader's isUrlAbsolute. */
        fun isAbsolute(url: String): Boolean {
            if (url.startsWith("//")) return true

            val scheme = url.indexOf("://")
            val dot = url.indexOf('.')
            val slash = url.indexOf('/')

            return scheme != -1 && dot != -1 && slash != -1 && url.indexOf(':') <= slash && scheme < dot
        }

        fun join(
            base: String,
            path: String,
        ): String =
            when {
                path.startsWith("//") -> "https:$path"
                base.endsWith('/') && path.startsWith('/') -> base + path.substring(1)
                !base.endsWith('/') && !path.startsWith('/') && path.isNotEmpty() -> "$base/$path"
                else -> base + path
            }
    }
}
