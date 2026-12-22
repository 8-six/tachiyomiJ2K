package eu.kanade.tachiyomi.ui.reader.novel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.cache.ChapterCache
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.History
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.database.tables.ChapterTable
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.novel.NovelChapterFiles
import eu.kanade.tachiyomi.novel.NovelTextSource
import eu.kanade.tachiyomi.novel.document.ChapterFailure
import eu.kanade.tachiyomi.novel.document.ChapterFailureKind
import eu.kanade.tachiyomi.novel.document.ChapterHtml
import eu.kanade.tachiyomi.novel.document.ChapterKey
import eu.kanade.tachiyomi.novel.document.ChapterLoadOptions
import eu.kanade.tachiyomi.novel.document.ChapterLoadPurpose
import eu.kanade.tachiyomi.novel.document.ChapterWarning
import eu.kanade.tachiyomi.novel.document.HtmlDocumentSource
import eu.kanade.tachiyomi.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.novel.document.NovelChapterResult
import eu.kanade.tachiyomi.novel.document.NovelDocumentRepository
import eu.kanade.tachiyomi.novel.document.NovelLocation
import eu.kanade.tachiyomi.novel.document.NovelResourceResult
import eu.kanade.tachiyomi.novel.document.ResourceKey
import eu.kanade.tachiyomi.novel.plugin.NovelPluginSource
import eu.kanade.tachiyomi.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.source.LocalSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.source.isIncognitoModeForSource
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.util.chapter.ChapterFilter
import eu.kanade.tachiyomi.util.chapter.ChapterSort
import eu.kanade.tachiyomi.util.chapter.updateTrackChapterRead
import eu.kanade.tachiyomi.util.system.launchIO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

// 8SIX -->

/** The active chapter window and its loads are confined to the main thread. */
internal class NovelReaderViewModel(
    private val db: DatabaseHelper = Injekt.get(),
    private val sourceManager: SourceManager = Injekt.get(),
    private val preferences: PreferencesHelper = Injekt.get(),
    private val chapterFilter: ChapterFilter = Injekt.get(),
    private val chapterCache: ChapterCache = Injekt.get(),
    private val downloadManager: DownloadManager = Injekt.get(),
) : ViewModel() {
    data class LoadedChapter(
        val chapter: Chapter,
        val content: NovelChapterDocument? = null,
        val resources: Map<ResourceKey, NovelResourceResult.Reference> = emptyMap(),
        val error: ChapterFailure? = null,
    ) {
        val id: Long get() = chapter.id!!
    }

    @Serializable
    data class Restore(
        val chapterId: Long,
        val offset: Int,
        val location: NovelLocation? = null,
        val quote: String? = null,
        val seek: Boolean = false,
        val anchor: String? = null,
    ) {
        fun resolve(document: NovelChapterDocument): Int =
            if (anchor != null) {
                document.anchors[anchor] ?: offset.coerceIn(0, document.length)
            } else if (quote != null) {
                document.highlightRange(offset, offset + quote.length, quote)?.start ?: document.offsets.fromLegacy(offset)
            } else {
                location?.let(document::resolve) ?: offset.coerceIn(0, document.length)
            }
    }

    data class State(
        val manga: Manga? = null,
        val chapters: List<LoadedChapter> = emptyList(),
        val restore: Restore? = null,
        val error: Int? = null,
        val reloadFailed: Boolean = false,
        val scriptFailed: Boolean = false,
    )

    private data class Entry(
        val manga: Manga,
        val chapters: List<Chapter>,
        val selected: Chapter,
        val hasTrackers: Boolean,
        val restore: Restore,
    )

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    val manga: Manga? get() = state.value.manga
    private var source: Source? = null
    private var initializing = false
    private var readingOrder: List<Chapter> = emptyList()
    private val loading = mutableMapOf<Long, Job>()
    private val progress = mutableMapOf<Long, NovelProgress.Snapshot>()
    private val trackedInSession = mutableSetOf<Long>()
    private val positions by lazy { NovelPositionStore(preferences.context) }
    private var hasTrackers = false
    private var readStart: Long? = null

    val anonymous: Boolean get() = manga?.let { isIncognitoModeForSource(it.source, preferences) } ?: preferences.incognitoMode().get()

    private fun seriesMode(manga: Manga) = preferences.novelSeriesReadingMode(NovelChapterParser.digest("${manga.source}:${manga.url}"))

    val selectedMode: Int get() = manga?.let { seriesMode(it).get() } ?: MODE_DEFAULT
    private val effectiveMode get() = selectedMode.takeUnless { it == MODE_DEFAULT } ?: preferences.novelReadingMode().get()
    val continuous: Boolean get() = effectiveMode != MODE_CHAPTER
    val paged: Boolean get() = effectiveMode == MODE_PAGED

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val readingMode =
        state
            .map { it.manga }
            .distinctUntilChanged()
            .flatMapLatest { manga ->
                val mode = manga?.let { seriesMode(it).asFlow() } ?: flowOf(MODE_DEFAULT)
                combine(mode, preferences.novelReadingMode().asFlow()) { selected, default ->
                    selected.takeUnless { it == MODE_DEFAULT } ?: default
                }
            }.distinctUntilChanged()

    fun setReadingMode(mode: Int) {
        manga?.let { seriesMode(it).set(mode) }
    }

    fun bookmarked(chapterId: Long?) = readingOrder.firstOrNull { it.id == chapterId }?.bookmark == true

    suspend fun toggleBookmark(chapterId: Long) {
        val chapter = readingOrder.firstOrNull { it.id == chapterId } ?: return
        val marked = !chapter.bookmark
        withContext(Dispatchers.IO) {
            db.updateReaderChapter(chapter, mapOf(ChapterTable.COL_BOOKMARK to marked)).executeAsBlocking()
        }
        chapter.bookmark = marked
    }

    /** The id of an online source, which can open its chapters in the WebView; null for local books. */
    val webSourceId: Long? get() = (source as? HttpSource)?.id

    /** The web address of a chapter, as the manga reader's WebView button opens it. */
    suspend fun chapterUrl(chapterId: Long): String? {
        val source = source as? HttpSource ?: return null
        val manga = manga ?: return null
        val chapter = readingOrder.find { it.id == chapterId } ?: return null
        if (source is NovelPluginSource) return source.chapterBase(chapter)
        return withContext(Dispatchers.IO) {
            runCatching { source.getChapterUrl(chapter) }.getOrNull()?.takeIf(String::isNotBlank)
                ?: runCatching { source.getChapterUrl(manga, chapter) }.getOrNull()
        }
    }

    fun linkedChapter(url: HttpUrl): Chapter? {
        val base = (source as? HttpSource)?.baseUrl?.toHttpUrlOrNull() ?: return null
        val target = url.newBuilder().fragment(null).build()
        return readingOrder.singleOrNull { chapter ->
            base
                .resolve(chapter.url)
                ?.newBuilder()
                ?.fragment(null)
                ?.build() == target
        }
    }

    fun init(
        mangaId: Long,
        chapterId: Long,
        saved: Restore?,
    ) {
        if (initializing || manga != null) return
        initializing = true
        viewModelScope.launch {
            NovelProgressWriter.drain()
            val entry =
                withContext(Dispatchers.IO) {
                    val entry = db.getManga(mangaId).executeAsBlocking() ?: return@withContext null
                    val chapters = db.getChapters(entry).executeAsBlocking()
                    val savedChapter = chapters.find { it.id == saved?.chapterId }
                    val selected = savedChapter ?: chapters.find { it.id == chapterId } ?: return@withContext null
                    val order =
                        chapterFilter
                            .filterChaptersForReader(chapters, entry, selected)
                            .sortedWith(ChapterSort(entry, chapterFilter, preferences).sortComparator(true))
                    val restore = saved?.takeIf { savedChapter != null } ?: restoreFromDisk(selected, entry)
                    Entry(entry, order, selected, db.getTracks(entry).executeAsBlocking().isNotEmpty(), restore)
                }
            if (entry == null) {
                mutableState.update { it.copy(error = R.string.chapter_not_found) }
                return@launch
            }
            source = sourceManager.getOrStub(entry.manga.source)
            readingOrder = entry.chapters
            hasTrackers = entry.hasTrackers
            readStart = System.currentTimeMillis()
            mutableState.value = State(entry.manga, listOf(LoadedChapter(entry.selected)), entry.restore)
            load(entry.selected)
        }
    }

    private fun restoreFromDisk(
        chapter: Chapter,
        manga: Manga,
    ): Restore {
        val id = chapter.id!!
        if (chapter.read) return Restore(id, 0)
        val offset = chapter.last_page_read.coerceAtLeast(0)
        val key = chapterKey(chapter, manga)
        val recorded = positions.load(id, offset)?.takeIf { it.chapter == key }
        return Restore(id, offset, recorded ?: NovelLocation(key, offset))
    }

    val chapterList: List<Chapter> get() = readingOrder

    fun consumeRestore(restore: Restore) = mutableState.update { if (it.restore == restore) it.copy(restore = null) else it }

    fun consumeReloadWarning() = mutableState.update { it.copy(reloadFailed = false) }

    fun consumeScriptWarning() = mutableState.update { it.copy(scriptFailed = false) }

    fun previousChapter(of: Long): Chapter? = readingOrder.getOrNull(readingOrder.indexOfFirst { it.id == of } - 1)

    fun nextChapter(of: Long): Chapter? =
        readingOrder.indexOfFirst { it.id == of }.takeIf { it >= 0 }?.let { readingOrder.getOrNull(it + 1) }

    fun appendNext() {
        val last = state.value.chapters.lastOrNull() ?: return
        if (last.content == null) return
        val next = nextChapter(last.id) ?: return
        mutableState.update { it.copy(chapters = it.chapters + LoadedChapter(next)) }
        load(next)
    }

    fun prependPrevious() {
        val first = state.value.chapters.firstOrNull() ?: return
        if (first.content == null) return
        val previous = previousChapter(first.id) ?: return
        mutableState.update { it.copy(chapters = listOf(LoadedChapter(previous)) + it.chapters) }
        load(previous)
    }

    fun open(
        chapter: Chapter,
        restore: Restore = Restore(chapter.id!!, 0),
    ) {
        val loaded = state.value.chapters.find { it.id == chapter.id }
        cancelOutside(setOf(chapter.id!!))
        mutableState.update { it.copy(chapters = listOf(loaded ?: LoadedChapter(chapter)), restore = restore) }
        if (loaded?.content == null && loaded?.error == null) load(chapter)
    }

    fun trimAround(current: Long) {
        val chapters = state.value.chapters
        val index = chapters.indexOfFirst { it.id == current }
        if (index < 0) return
        val from = (index - KEEP_AROUND).coerceAtLeast(0)
        val to = (index + KEEP_AROUND).coerceAtMost(chapters.lastIndex)
        if (from == 0 && to == chapters.lastIndex) return
        val kept = chapters.subList(from, to + 1).toList()
        cancelOutside(kept.mapTo(mutableSetOf()) { it.id })
        mutableState.update { it.copy(chapters = kept) }
    }

    private fun cancelOutside(ids: Set<Long>) {
        loading.keys
            .toList()
            .filterNot { it in ids }
            .forEach { loading.remove(it)?.cancel() }
    }

    fun reload(chapterId: Long) {
        val loaded = state.value.chapters.find { it.id == chapterId } ?: return
        loading.remove(chapterId)?.cancel()
        replace(loaded.copy(error = null))
        load(loaded.chapter, force = true)
    }

    private fun load(
        chapter: Chapter,
        force: Boolean = false,
    ) {
        val id = chapter.id ?: return
        if (loading[id]?.isActive == true) return
        val manga = manga ?: return
        val source = source ?: return
        val job =
            viewModelScope.launch(start = CoroutineStart.LAZY) {
                try {
                    val report =
                        try {
                            loadDocument(chapter, manga, source, force)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            NovelDocumentRepository.Loaded(NovelChapterResult.Failed(ChapterFailure(ChapterFailureKind.PLUGIN, e)))
                        }
                    val current = state.value.chapters.find { it.id == id } ?: return@launch
                    when (val result = report.result) {
                        is NovelChapterResult.Ready -> {
                            val fallback = ChapterWarning.RELOAD_FAILED in result.warnings
                            val updated = current.copy(content = result.document, resources = report.resources, error = null)
                            replace(updated, warning = fallback, scriptFailed = ChapterWarning.SCRIPT_FAILED in result.warnings)
                        }
                        is NovelChapterResult.Failed -> {
                            if (current.content == null) {
                                replace(current.copy(error = result.failure))
                            } else {
                                replace(current, warning = true)
                            }
                        }
                    }
                } finally {
                    if (loading[id] === coroutineContext[Job]) loading.remove(id)
                }
            }
        loading[id] = job
        job.start()
    }

    private suspend fun loadDocument(
        chapter: Chapter,
        manga: Manga,
        source: Source,
        force: Boolean,
    ): NovelDocumentRepository.Loaded {
        val key = chapterKey(chapter, manga)
        val headers = (source as? HttpSource)?.headers

        suspend fun baseUrl(chapter: SChapter): String? =
            when (source) {
                is NovelPluginSource -> source.chapterBase(chapter)
                is HttpSource -> source.getChapterUrl(chapter)
                else -> null
            }
        val online =
            when (source) {
                is NovelPluginSource -> source.documentSource(key)
                is LocalSource -> null
                is NovelTextSource ->
                    HtmlDocumentSource(
                        key,
                        headers,
                    ) { model -> ChapterHtml(source.getChapterText(model), baseUrl(model)) }
                else -> null
            }
        val disk =
            when (source) {
                is LocalSource -> null
                is NovelPluginSource -> source.documentSource(key) { downloaded(chapter, manga, source, ::baseUrl) }
                else -> HtmlDocumentSource(key, headers) { downloaded(chapter, manga, source, ::baseUrl) }
            }
        val anonymous = isIncognitoModeForSource(manga.source, preferences)
        val repo =
            NovelDocumentRepository(
                online = online,
                downloaded = disk,
                epub = (source as? LocalSource)?.documentSource(key),
                cached = {
                    chapterCache.getNovelText(chapter)?.let { html -> ChapterHtml(html, baseUrl(chapter)) }
                },
                cache = { if (!anonymous) chapterCache.putNovelText(chapter, it) },
                invalidate = { if (!anonymous) chapterCache.removeNovelText(chapter, it) },
            )
        val options = ChapterLoadOptions(if (force) ChapterLoadPurpose.RELOAD else ChapterLoadPurpose.READ)
        return repo.load(chapter, options) { raw ->
            if (source is NovelPluginSource) source.documentSource(key) { raw } else HtmlDocumentSource(key, headers) { raw }
        }
    }

    private suspend fun downloaded(
        chapter: Chapter,
        manga: Manga,
        source: Source,
        baseUrl: suspend (Chapter) -> String?,
    ): ChapterHtml? {
        if (!downloadManager.isChapterDownloaded(chapter, manga)) return null
        val dir = downloadManager.findChapterDir(chapter, manga, source) ?: return null
        val local = mutableSetOf<String>()
        val html = NovelChapterFiles.read(preferences.context, dir, chapter.id!!) { local += it } ?: return null
        return ChapterHtml(html, baseUrl(chapter), local)
    }

    private fun chapterKey(
        chapter: Chapter,
        manga: Manga,
    ) = ChapterKey(manga.source, manga.url, chapter.url)

    private fun replace(
        chapter: LoadedChapter,
        warning: Boolean = false,
        scriptFailed: Boolean = false,
    ) {
        mutableState.update { state ->
            state.copy(
                chapters = state.chapters.map { if (it.id == chapter.id) chapter else it },
                reloadFailed = warning || state.reloadFailed,
                scriptFailed = scriptFailed || state.scriptFailed,
            )
        }
    }

    fun saveProgress(
        chapter: Chapter,
        content: NovelChapterDocument,
        offset: Int,
        finished: Boolean = false,
    ) {
        val manga = manga ?: return
        val id = chapter.id ?: return
        val anonymous = isIncognitoModeForSource(manga.source, preferences)
        val previous = progress[id] ?: NovelProgress.Snapshot.of(chapter)
        val snapshot = NovelProgress.snapshot(previous, content, offset, finished)
        val markRead = snapshot.read && !previous.read
        if (markRead && (!anonymous || hasTrackers) && preferences.autoUpdateTrack() && trackedInSession.add(id)) {
            val number = chapter.chapter_number
            launchIO { updateTrackChapterRead(db, preferences, manga.id, number, true) }
        }
        if (anonymous || snapshot == previous) return
        progress[id] = snapshot
        val detached =
            Chapter.create().apply {
                copyFrom(chapter)
                last_page_read = snapshot.storedOffset
                pages_left = snapshot.percentLeft
                read = snapshot.read
            }
        val remove = if (markRead) removalTarget(detached) else null
        NovelProgressWriter.write {
            db.updateChapterProgress(detached).executeAsBlocking()
            snapshot.location?.let { positions.save(id, snapshot.storedOffset, it) }
            if (remove != null) enqueueRemove(remove, manga)
        }
    }

    private fun removalTarget(chapter: Chapter): Chapter? {
        val slots = preferences.removeAfterReadSlots().get()
        if (slots == -1) return null
        val target = readingOrder.getOrNull(readingOrder.indexOfFirst { it.id == chapter.id } - slots) ?: return null
        return if (target.id == chapter.id || progress[target.id]?.read == true || target.read) {
            Chapter.create().apply { copyFrom(target) }
        } else {
            null
        }
    }

    private fun enqueueRemove(
        chapter: Chapter,
        manga: Manga,
    ) {
        val excluded = preferences.removeExcludeCategories().get().map(String::toInt)
        if (excluded.isNotEmpty()) {
            val categories =
                db
                    .getCategoriesForManga(manga)
                    .executeAsBlocking()
                    .mapNotNull { it.id }
                    .ifEmpty { listOf(0) }
            if (categories.any { it in excluded }) return
        }
        if (downloadManager.isChapterDownloaded(chapter, manga)) downloadManager.enqueueDeleteChapters(listOf(chapter), manga)
    }

    override fun onCleared() {
        if (manga?.let { !isIncognitoModeForSource(it.source, preferences) } == true) {
            NovelProgressWriter.write { downloadManager.deletePendingChapters() }
        }
        super.onCleared()
    }

    fun saveHistory(chapter: Chapter) {
        val manga = manga ?: return
        if (isIncognitoModeForSource(manga.source, preferences)) return
        val now = System.currentTimeMillis()
        val session = readStart?.let { now - it } ?: 0
        readStart = now
        val history = History.create(chapter).apply { last_read = now }
        NovelProgressWriter.write {
            val previous = db.getHistoryByChapterId(history.chapter_id).executeAsBlocking()?.time_read ?: 0
            history.time_read = previous + session
            db.upsertHistoryLastRead(history).executeAsBlocking()
        }
    }

    fun resumeTimer() {
        readStart = System.currentTimeMillis()
    }

    companion object {
        const val MODE_CONTINUOUS = 0
        const val MODE_DEFAULT = -1
        const val MODE_CHAPTER = 1
        const val MODE_PAGED = 2
        const val KEEP_AROUND = 2
    }
}
// 8SIX <--
