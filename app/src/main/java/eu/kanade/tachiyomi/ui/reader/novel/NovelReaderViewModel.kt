package eu.kanade.tachiyomi.ui.reader.novel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.data.cache.ChapterCache
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.History
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.novel.NovelChapterFiles
import eu.kanade.tachiyomi.novel.NovelTextSource
import eu.kanade.tachiyomi.novel.text.NovelChapterContent
import eu.kanade.tachiyomi.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.source.isIncognitoModeForSource
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.util.chapter.ChapterFilter
import eu.kanade.tachiyomi.util.chapter.ChapterSort
import eu.kanade.tachiyomi.util.chapter.updateTrackChapterRead
import eu.kanade.tachiyomi.util.system.launchIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.util.Date

// 8SIX -->

/**
 * State of the novel reader: the chapters loaded around the one being read, in reading order. Continuous scrolling
 * keeps up to [KEEP_AROUND] chapters on each side of the current one; one-chapter mode keeps only the current one.
 * Progress is a character offset in `last_page_read`.
 */
class NovelReaderViewModel(
    private val db: DatabaseHelper = Injekt.get(),
    private val sourceManager: SourceManager = Injekt.get(),
    private val preferences: PreferencesHelper = Injekt.get(),
    private val chapterFilter: ChapterFilter = Injekt.get(),
    private val chapterCache: ChapterCache = Injekt.get(),
    private val downloadManager: DownloadManager = Injekt.get(),
) : ViewModel() {
    /** A chapter in the reader. [content] is null while it loads; [error] is set when it could not be loaded. */
    data class LoadedChapter(
        val chapter: Chapter,
        val content: NovelChapterContent? = null,
        val error: String? = null,
    ) {
        val id: Long get() = chapter.id!!
    }

    data class State(
        val manga: Manga? = null,
        val chapters: List<LoadedChapter> = emptyList(),
        /** Where to open: a chapter and a character offset in it. Consumed once by the activity. */
        val restore: Pair<Long, Int>? = null,
        val error: String? = null,
    )

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    var manga: Manga? = null
        private set
    private var source: Source? = null
    private var readingOrder: List<Chapter> = emptyList()
    private val loading = mutableMapOf<Long, Job>()
    private var hasTrackers = false
    private var readStart: Long? = null

    /** Whether chapters follow one another: in continuous scrolling and in paged mode. */
    val continuous: Boolean get() = preferences.novelReadingMode().get() != MODE_CHAPTER

    val paged: Boolean get() = preferences.novelReadingMode().get() == MODE_PAGED

    fun init(
        mangaId: Long,
        chapterId: Long,
    ) {
        if (manga != null) return
        viewModelScope.launchIO {
            val manga = db.getManga(mangaId).executeAsBlocking()
            if (manga == null) {
                mutableState.update { it.copy(error = "Entry not found") }
                return@launchIO
            }
            this@NovelReaderViewModel.manga = manga
            source = sourceManager.getOrStub(manga.source)
            hasTrackers = db.getTracks(manga).executeAsBlocking().isNotEmpty()
            val chapters = db.getChapters(manga).executeAsBlocking()
            val selected = chapters.find { it.id == chapterId }
            if (selected == null) {
                mutableState.update { it.copy(error = "Chapter not found") }
                return@launchIO
            }
            readingOrder =
                chapterFilter
                    .filterChaptersForReader(chapters, manga, selected)
                    .sortedWith(ChapterSort(manga, chapterFilter, preferences).sortComparator(true))
            val offset = if (selected.read) 0 else selected.last_page_read.coerceAtLeast(0)
            mutableState.update {
                it.copy(manga = manga, chapters = listOf(LoadedChapter(selected)), restore = selected.id!! to offset)
            }
            readStart = System.currentTimeMillis()
            load(selected)
        }
    }

    /** The chapters in reading order, for the contents list. */
    val chapterList: List<Chapter> get() = readingOrder

    fun consumeRestore() = mutableState.update { it.copy(restore = null) }

    fun previousChapter(of: Long): Chapter? = readingOrder.getOrNull(readingOrder.indexOfFirst { it.id == of } - 1)

    fun nextChapter(of: Long): Chapter? = readingOrder.getOrNull(readingOrder.indexOfFirst { it.id == of } + 1)

    /** Continuous mode: adds the chapter after the last one loaded. */
    fun appendNext() {
        val last = state.value.chapters.lastOrNull() ?: return
        if (last.content == null) return
        val next = nextChapter(last.id) ?: return
        mutableState.update { it.copy(chapters = it.chapters + LoadedChapter(next)) }
        load(next)
    }

    /** Continuous mode: adds the chapter before the first one loaded. */
    fun prependPrevious() {
        val first = state.value.chapters.firstOrNull() ?: return
        if (first.content == null) return
        val previous = previousChapter(first.id) ?: return
        mutableState.update { it.copy(chapters = listOf(LoadedChapter(previous)) + it.chapters) }
        load(previous)
    }

    /** Opens [chapter] alone, at [offset] (the start by default), as from the chapter list or in one-chapter mode. */
    fun open(
        chapter: Chapter,
        offset: Int = 0,
    ) {
        val loaded = state.value.chapters.find { it.id == chapter.id }
        mutableState.update { it.copy(chapters = listOf(loaded ?: LoadedChapter(chapter)), restore = chapter.id!! to offset) }
        if (loaded?.content == null) load(chapter)
    }

    /** Drops chapters more than [KEEP_AROUND] away from [current]; returns whether any was dropped. */
    fun trimAround(current: Long) {
        val chapters = state.value.chapters
        val index = chapters.indexOfFirst { it.id == current }
        if (index < 0) return
        val from = (index - KEEP_AROUND).coerceAtLeast(0)
        val to = (index + KEEP_AROUND).coerceAtMost(chapters.lastIndex)
        if (from == 0 && to == chapters.lastIndex) return
        mutableState.update { it.copy(chapters = chapters.subList(from, to + 1)) }
    }

    fun retry(chapterId: Long) {
        val loaded = state.value.chapters.find { it.id == chapterId } ?: return
        replace(loaded.copy(error = null))
        load(loaded.chapter)
    }

    private fun load(chapter: Chapter) {
        val id = chapter.id ?: return
        if (loading[id]?.isActive == true) return
        loading[id] =
            viewModelScope.launch(Dispatchers.IO) {
                val result =
                    runCatching {
                        val start = System.nanoTime()
                        val html =
                            downloaded(chapter)
                                ?: chapterCache.getNovelText(chapter)
                                ?: fetch(chapter).also { chapterCache.putNovelText(chapter, it) }
                        val fetched = System.nanoTime()
                        val baseUrl = (source as? HttpSource)?.let { runCatching { it.getChapterUrl(chapter) }.getOrNull() }
                        val content = withContext(Dispatchers.Default) { NovelChapterParser.parse(html, baseUrl) }
                        Timber.d(
                            "Novel chapter %s: %d characters, text in %d ms, parsed in %d ms",
                            chapter.name,
                            content.length,
                            (fetched - start) / 1_000_000,
                            (System.nanoTime() - fetched) / 1_000_000,
                        )
                        content
                    }
                val current = state.value.chapters.find { it.id == id } ?: return@launch
                replace(
                    result.fold(
                        { current.copy(content = it, error = null) },
                        { current.copy(error = it.message ?: it.javaClass.simpleName) },
                    ),
                )
            }
    }

    /** The text of a downloaded chapter, with its images pointing at the local copies. */
    private fun downloaded(chapter: Chapter): String? {
        val manga = manga ?: return null
        val source = source ?: return null
        if (!downloadManager.isChapterDownloaded(chapter, manga)) return null
        val dir = downloadManager.findChapterDir(chapter, manga, source) ?: return null
        return runCatching { NovelChapterFiles.read(preferences.context, dir, chapter.id!!) }
            .onSuccess { Timber.d("Novel chapter %s: read from the download %s", chapter.name, dir.name) }
            .onFailure { Timber.e(it, "Novel reader: could not read the download of %s", chapter.name) }
            .getOrNull()
    }

    private suspend fun fetch(chapter: Chapter): String {
        val source = source as? NovelTextSource ?: error("${this.source?.name ?: "This source"} is not installed")
        return source.getChapterText(chapter)
    }

    private fun replace(chapter: LoadedChapter) {
        mutableState.update { state -> state.copy(chapters = state.chapters.map { if (it.id == chapter.id) chapter else it }) }
    }

    /** Saves the reading position in [chapter]; [finished] marks it read and updates the trackers. */
    fun saveProgress(
        chapter: Chapter,
        offset: Int,
        finished: Boolean,
        length: Int = 0,
    ) {
        val manga = manga ?: return
        val incognito = isIncognitoModeForSource(manga.source, preferences)
        if (incognito && !hasTrackers) return
        val markRead = finished && !chapter.read
        if (chapter.last_page_read == offset && !markRead) return
        chapter.last_page_read = offset
        if (markRead) deleteAfterRead(chapter)
        // 8SIX: for a novel, pages_left holds the percent left, shown as "n% read"
        if (length > 0) chapter.pages_left = NovelProgress.percentLeft(offset, length)
        if (markRead) chapter.read = true
        // Not tied to the reader: leaving it must not cancel the save
        launchIO {
            db.updateChapterProgress(chapter).executeAsBlocking()
            if (markRead && preferences.autoUpdateTrack()) {
                updateTrackChapterRead(db, preferences, manga.id, chapter.chapter_number, true)
            }
        }
    }

    /**
     * "Remove after read": once [chapter] is read, queues the deletion of the downloaded chapter the setting points at
     * (the read one, or one to five before it). Deleted when the reader closes, like in the manga reader.
     */
    private fun deleteAfterRead(chapter: Chapter) {
        val manga = manga ?: return
        val slots = preferences.removeAfterReadSlots().get()
        if (slots == -1) return
        val target = readingOrder.getOrNull(readingOrder.indexOfFirst { it.id == chapter.id } - slots) ?: return
        if (target.id != chapter.id && !target.read) return
        launchIO {
            val excluded = preferences.removeExcludeCategories().get().map(String::toInt)
            if (excluded.isNotEmpty()) {
                val categories =
                    db
                        .getCategoriesForManga(manga)
                        .executeAsBlocking()
                        .mapNotNull { it.id }
                        .ifEmpty { listOf(0) }
                if (categories.any { it in excluded }) return@launchIO
            }
            if (downloadManager.isChapterDownloaded(target, manga)) downloadManager.enqueueDeleteChapters(listOf(target), manga)
        }
    }

    override fun onCleared() {
        launchIO { downloadManager.deletePendingChapters() }
        super.onCleared()
    }

    /** Records reading time and the last read date of [chapter] in the history. */
    fun saveHistory(chapter: Chapter) {
        val manga = manga ?: return
        if (isIncognitoModeForSource(manga.source)) return
        val now = Date().time
        val session = readStart?.let { now - it } ?: 0
        readStart = now
        launchIO {
            val previous = db.getHistoryByChapterUrl(chapter.url).executeAsBlocking()?.time_read ?: 0
            val history =
                History.create(chapter).apply {
                    last_read = now
                    time_read = previous + session
                }
            db.upsertHistoryLastRead(history).executeAsBlocking()
        }
    }

    fun resumeTimer() {
        readStart = System.currentTimeMillis()
    }

    fun sourceHeaders() = (source as? HttpSource)?.headers

    companion object {
        const val MODE_CONTINUOUS = 0
        const val MODE_CHAPTER = 1
        const val MODE_PAGED = 2
        const val KEEP_AROUND = 2
    }
}
// 8SIX <--
