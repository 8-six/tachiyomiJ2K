package eu.kanade.tachiyomi.novel.plugin

import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.novel.NovelTextSource
import eu.kanade.tachiyomi.novel.document.ChapterHtml
import eu.kanade.tachiyomi.novel.document.ChapterKey
import eu.kanade.tachiyomi.novel.document.HtmlDocumentSource
import eu.kanade.tachiyomi.novel.document.NovelDocumentSource
import eu.kanade.tachiyomi.novel.epub.NovelCss
import eu.kanade.tachiyomi.novel.runtime.NovelChapterItem
import eu.kanade.tachiyomi.novel.runtime.NovelItem
import eu.kanade.tachiyomi.novel.runtime.NovelPluginApi
import eu.kanade.tachiyomi.novel.runtime.NovelPluginStorage
import eu.kanade.tachiyomi.novel.runtime.NovelRuntimePool
import eu.kanade.tachiyomi.novel.runtime.SourceNovel
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Headers
import java.util.concurrent.ConcurrentHashMap

// 8SIX -->

/**
 * An LNReader plugin as a catalogue source. Entries and chapters keep the plugin's own paths as URLs, as LNReader
 * does, so library entries survive a change of the plugin's domain. Chapters are text: see [getChapterText].
 */
open class NovelPluginSource(
    val plugin: InstalledNovelPlugin,
    private val pool: NovelRuntimePool,
    private val runReaderScript: (suspend (String, String) -> String)? = null,
) : HttpSource(),
    NovelTextSource {
    val pluginId: String get() = plugin.id

    override val id: Long = plugin.entry.sourceId
    override val name: String = plugin.entry.name
    override val lang: String = plugin.entry.language
    override val baseUrl: String = plugin.meta.site.ifBlank { plugin.entry.site }
    override val supportsLatest: Boolean = true

    private val meta get() = plugin.meta

    private suspend fun <T> withPlugin(block: suspend (NovelPluginApi) -> T): T =
        pool.use(pluginId) { context -> block(NovelPluginApi { method, args -> context.call(method, args) }) }

    override fun headersBuilder(): Headers.Builder =
        super.headersBuilder().apply {
            set("Referer", baseUrl)
            (meta.imageRequestInit?.get("headers") as? JsonObject)?.forEach { (name, value) ->
                (value as? JsonPrimitive)?.contentOrNull?.let { set(name, it) }
            }
        }

    override suspend fun getPopularManga(page: Int): MangasPage = withPlugin { it.popularNovels(page, showLatestNovels = false).toPage() }

    override suspend fun getLatestUpdates(page: Int): MangasPage = withPlugin { it.popularNovels(page, showLatestNovels = true).toPage() }

    /** A blank query with changed filters browses with them, as LNReader does; otherwise this is a text search. */
    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage =
        withPlugin { api ->
            if (query.isBlank()) {
                api.popularNovels(page, filters = NovelPluginFilters.toValues(filters)).toPage()
            } else if (meta.has("searchNovels")) {
                api.searchNovels(query.trim(), page).toPage()
            } else {
                MangasPage(emptyList(), false)
            }
        }

    override fun getFilterList(): FilterList = NovelPluginFilters.toFilterList(meta.filters)

    override suspend fun getMangaDetails(manga: SManga): SManga = novel(manga.url).toSManga(manga.url)

    override suspend fun getChapterList(manga: SManga): List<SChapter> {
        val novel = novel(manga.url)
        val pages = novel.totalPages ?: 0
        val firstExtra = if (novel.chapters.isEmpty()) 1 else 2
        val chapters =
            if (pages >= firstExtra && meta.has("parsePage")) {
                val limit = Semaphore(PAGE_PARALLELISM)
                val rest =
                    coroutineScope {
                        (firstExtra..pages)
                            .map { page ->
                                async { limit.withPermit { withPlugin { it.parsePage(manga.url, page.toString()) }.chapters } }
                            }.awaitAll()
                    }
                novel.chapters + rest.flatten()
            } else {
                novel.chapters
            }
        // Plugins list chapters oldest first; the app keeps the newest first
        return chapters
            .distinctBy { it.path }
            .mapIndexed { index, item -> item.toSChapter(index) }
            .reversed()
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> = listOf(Page(0, chapter.url))

    override suspend fun getChapterText(chapter: SChapter): String = withPlugin { it.parseChapter(chapter.url) }

    private val readerCss by lazy { plugin.assets.css?.let { NovelCss.parse(it, 384) } }

    internal suspend fun documentSource(
        key: ChapterKey,
        read: suspend (SChapter) -> ChapterHtml? = { chapter ->
            val html = getChapterText(chapter)
            ChapterHtml(html, chapterBase(chapter))
        },
    ): NovelDocumentSource {
        val script = plugin.assets.js
        val runner = runReaderScript
        val transform: (suspend (String) -> String)? =
            if (script != null && runner != null) {
                { html -> runner(html, script) }
            } else {
                null
            }
        val css = withContext(Dispatchers.Default) { readerCss }
        return HtmlDocumentSource(key, headers, css, transform, read)
    }

    internal suspend fun chapterBase(chapter: SChapter): String {
        val path = chapter.url
        if (isAbsolute(path)) return path
        if (meta.has("resolveUrl")) {
            val resolved =
                try {
                    withTimeoutOrNull(RESOLVE_TIMEOUT_MILLIS) { withPlugin { it.resolveUrl(path, false) } }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
            if (!resolved.isNullOrBlank()) return resolved
        }
        return join(baseUrl, path)
    }

    override fun getMangaUrl(manga: SManga): String = resolve(manga.url, isNovel = true)

    override fun getChapterUrl(chapter: SChapter): String = resolve(chapter.url, isNovel = false)

    /** Absolute URL of a plugin path, through the plugin's `resolveUrl` when it has one (as LNReader). */
    fun resolve(
        path: String,
        isNovel: Boolean,
    ): String {
        if (isAbsolute(path)) return path
        if (meta.has("resolveUrl")) {
            val resolved =
                runCatching {
                    runBlocking { withTimeoutOrNull(RESOLVE_TIMEOUT_MILLIS) { withPlugin { it.resolveUrl(path, isNovel) } } }
                }.getOrNull()
            if (!resolved.isNullOrBlank()) return resolved
        }
        return join(baseUrl, path)
    }

    /** parseNovel once for details and chapters: a library update asks for both at the same time. */
    private val pending = ConcurrentHashMap<String, CompletableDeferred<SourceNovel>>()

    private suspend fun novel(path: String): SourceNovel {
        val fresh = CompletableDeferred<SourceNovel>()
        val running = pending.putIfAbsent(path, fresh)
        if (running != null) return running.await()
        try {
            val novel = withPlugin { it.parseNovel(path) }
            fresh.complete(novel)
            return novel
        } catch (e: Throwable) {
            fresh.completeExceptionally(e)
            throw e
        } finally {
            pending.remove(path, fresh)
        }
    }

    private fun List<NovelItem>.toPage() = MangasPage(map { it.toSManga() }, isNotEmpty())

    private fun NovelItem.toSManga() =
        SManga.create().also {
            it.url = path
            it.title = name
            it.thumbnail_url = cover?.let(::absolute)
        }

    private fun SourceNovel.toSManga(path: String) =
        SManga.create().also {
            it.url = path
            it.title = name
            it.author = author
            it.artist = artist
            it.description =
                listOfNotNull(
                    summary?.trim()?.takeIf(String::isNotEmpty),
                    rating?.let { r ->
                        "★ %.1f".format(r)
                    },
                ).joinToString("\n\n").ifEmpty { null }
            it.genre =
                genres
                    ?.split(',')
                    ?.map(String::trim)
                    ?.filter(String::isNotEmpty)
                    ?.joinToString()
            it.status = statusOf(status)
            it.thumbnail_url = cover?.let(::absolute)
            it.initialized = true
        }

    private fun NovelChapterItem.toSChapter(index: Int) =
        SChapter.create().also {
            it.url = path
            it.name = name.ifBlank { "Chapter ${index + 1}" }
            it.date_upload = NovelDates.parse(releaseTime)
            it.chapter_number = chapterNumber?.toFloat() ?: -1f
            it.scanlator = scanlatorText()
        }

    private fun absolute(url: String) = if (isAbsolute(url) || url.startsWith("data:")) url else join(baseUrl, url)

    companion object {
        fun create(
            plugin: InstalledNovelPlugin,
            pool: NovelRuntimePool,
            storage: NovelPluginStorage,
            runReaderScript: (suspend (String, String) -> String)? = null,
        ): NovelPluginSource {
            val settings = NovelPluginSettings(plugin.id, plugin.meta.pluginSettings, storage)
            return if (settings.isEmpty) {
                NovelPluginSource(
                    plugin,
                    pool,
                    runReaderScript,
                )
            } else {
                Configurable(plugin, pool, settings, runReaderScript)
            }
        }

        private const val PAGE_PARALLELISM = 3
        private const val RESOLVE_TIMEOUT_MILLIS = 3_000L

        fun statusOf(status: String?): Int =
            when (status?.trim()?.lowercase()) {
                "ongoing" -> SManga.ONGOING
                "completed" -> SManga.COMPLETED
                "licensed" -> SManga.LICENSED
                "publishing finished" -> SManga.PUBLISHING_FINISHED
                "cancelled" -> SManga.CANCELLED
                "on hiatus" -> SManga.ON_HIATUS
                else -> SManga.UNKNOWN
            }

        /** LNReader's isUrlAbsolute. */
        fun isAbsolute(url: String): Boolean {
            if (url.startsWith("//")) return true
            val scheme = url.indexOf("://")
            if (scheme == -1 || url.indexOf('.') == -1 || url.indexOf('/') == -1) return false
            if (url.indexOf(':') > url.indexOf('/')) return false
            return scheme < url.indexOf('.')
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

    /** A plugin with `pluginSettings`: the source settings screen edits them. */
    class Configurable(
        plugin: InstalledNovelPlugin,
        pool: NovelRuntimePool,
        val settings: NovelPluginSettings,
        runReaderScript: (suspend (String, String) -> String)?,
    ) : NovelPluginSource(plugin, pool, runReaderScript),
        ConfigurableSource {
        override fun setupPreferenceScreen(screen: PreferenceScreen) = settings.setupPreferenceScreen(screen)
    }
}
// 8SIX <--
