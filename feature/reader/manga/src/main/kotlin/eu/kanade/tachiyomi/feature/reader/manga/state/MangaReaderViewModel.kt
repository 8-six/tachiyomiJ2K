package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.ReadingProgressRecorder
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.domain.session.ReadingSession
import eu.kanade.tachiyomi.domain.session.ReadingSessionResult
import eu.kanade.tachiyomi.domain.session.ResumePositionResult
import eu.kanade.tachiyomi.domain.session.movedToNext
import eu.kanade.tachiyomi.domain.session.movedToPrevious
import eu.kanade.tachiyomi.domain.session.openReadingSession
import eu.kanade.tachiyomi.domain.session.resumePosition
import eu.kanade.tachiyomi.domain.session.withSavedProgress
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import eu.kanade.tachiyomi.feature.reader.shared.toReaderError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MangaReaderViewModel(
    private val key: WorkKey,
    private val startChapterPath: String,
    private val library: LibraryRepository,
    private val content: ReaderContentLoader,
    private val exitProgress: ReaderExitProgress,
) : ViewModel() {
    private val _state = MutableStateFlow(MangaReaderUiState())

    val state: StateFlow<MangaReaderUiState> = _state.asStateFlow()

    private val kind = MediaKind.MANGA
    private val recorder = ReadingProgressRecorder(library = library, key = key, kind = kind)
    private val saveMutex = Mutex()
    private var session: ReadingSession? = null
    private var workTitle: String = ""
    private var saved: ProgressSnapshot? = null
    private var currentCandidate: ProgressSnapshot? = null
    private var isCurrentAtEnd: Boolean = false
    private var pageCount: Int = 0
    private var pageLoad: Job? = null

    init {
        openSession(chapterPath = startChapterPath)
    }

    fun onEvent(event: MangaReaderEvent) {
        _state.update { it.reduce(event) }

        when (event) {
            is MangaReaderEvent.PageShown -> {
                if (!_state.value.isLoading && _state.value.error == null) loadPage(_state.value.currentPage)
            }

            MangaReaderEvent.PauseRequested -> {
                forceSave()
            }

            MangaReaderEvent.NextChapterRequested -> {
                moveChapter(next = true)
            }

            MangaReaderEvent.PreviousChapterRequested -> {
                moveChapter(next = false)
            }

            MangaReaderEvent.Loading,
            is MangaReaderEvent.ChapterLoaded,
            is MangaReaderEvent.PageLoaded,
            is MangaReaderEvent.LoadFailed,
            -> {}
        }
    }

    private fun openSession(chapterPath: String) {
        viewModelScope.launch {
            val entry = library.getWork(key)

            if (entry == null) {
                onEvent(MangaReaderEvent.LoadFailed(ReaderError.ENTRY_MISSING))
            } else {
                workTitle = entry.work.title

                when (
                    val opened =
                        openReadingSession(kind = kind, chapters = entry.chapters, currentChapterPath = chapterPath)
                ) {
                    is ReadingSessionResult.Failed -> {
                        onEvent(MangaReaderEvent.LoadFailed(opened.failure.toReaderError()))
                    }

                    is ReadingSessionResult.Ready -> {
                        session = opened.session
                        loadCurrentChapter()
                    }
                }
            }
        }
    }

    private suspend fun loadCurrentChapter() {
        val current = session ?: return
        val chapter = current.currentChapter

        pageLoad?.cancel()
        onEvent(MangaReaderEvent.Loading)

        when (val result = content.mangaPageNames(key = key, chapterPath = chapter.path)) {
            is ChapterContentResult.Failed -> {
                onEvent(MangaReaderEvent.LoadFailed(result.reason.toReaderError()))
            }

            is ChapterContentResult.Ready -> {
                val pages = result.content
                val page = if (pages.isEmpty()) null else resumedPage(chapter = chapter, pageCount = pages.size)

                if (page == null) {
                    val error =
                        if (pages.isEmpty()) ReaderError.CONTENT_EMPTY else ReaderError.SESSION_FAILED

                    onEvent(MangaReaderEvent.LoadFailed(error))
                } else {
                    pageCount = pages.size
                    saved =
                        ProgressSnapshot(
                            chapterPath = chapter.path,
                            position = chapter.position,
                            isRead = chapter.isRead,
                        )
                    currentCandidate =
                        ProgressSnapshot(
                            chapterPath = chapter.path,
                            position = ReadingPosition.Page(page.toLong()),
                            isRead = false,
                        )
                    isCurrentAtEnd = false
                    onEvent(
                        MangaReaderEvent.ChapterLoaded(
                            title = workTitle,
                            chapterTitle = chapter.title,
                            pages = pages,
                            page = page,
                            hasPreviousChapter = current.previousChapter != null,
                            hasNextChapter = current.nextChapter != null,
                        ),
                    )
                }
            }
        }
    }

    private fun loadPage(index: Int) {
        val chapterPath = session?.currentChapterPath ?: return
        val name = _state.value.pages.getOrNull(index) ?: return

        pageLoad?.cancel()
        pageLoad =
            viewModelScope.launch {
                when (val result = content.mangaPage(key = key, chapterPath = chapterPath, name = name)) {
                    is ChapterContentResult.Ready -> {
                        if (session?.currentChapterPath == chapterPath && _state.value.currentPage == index) {
                            onEvent(MangaReaderEvent.PageLoaded(index = index, bitmap = result.content))
                            recordProgress(end = index == pageCount - 1)
                        }
                    }

                    is ChapterContentResult.Failed -> {
                        if (session?.currentChapterPath == chapterPath && _state.value.currentPage == index) {
                            onEvent(MangaReaderEvent.LoadFailed(result.reason.toReaderError()))
                        }
                    }
                }
            }
    }

    private fun resumedPage(
        chapter: Chapter,
        pageCount: Int,
    ): Int? =
        when (val resumed = resumePosition(chapter = chapter, kind = kind, contentLength = pageCount)) {
            is ResumePositionResult.Failed -> {
                null
            }

            is ResumePositionResult.Ready -> {
                val position = resumed.position

                if (position is ReadingPosition.Page) position.index.toInt() else null
            }
        }

    private fun recordProgress(end: Boolean) {
        val chapter = session?.currentChapter ?: return
        val page = _state.value.currentPage
        val candidate =
            ProgressSnapshot(chapterPath = chapter.path, position = ReadingPosition.Page(page.toLong()), isRead = false)

        currentCandidate = candidate
        isCurrentAtEnd = end
        viewModelScope.launch {
            saveMutex.withLock {
                saved = recorder.record(saved = saved ?: candidate, candidate = candidate, isAtChapterEnd = end)
            }
        }
    }

    private fun forceSave() {
        val candidate = currentCandidate ?: return

        exitProgress.save(key = key, progress = candidate.copy(isRead = candidate.isRead || isCurrentAtEnd))
    }

    private suspend fun saveNow() {
        val candidate = currentCandidate ?: return

        saved =
            recorder.record(
                saved = saved ?: candidate,
                candidate = candidate,
                isAtChapterEnd = isCurrentAtEnd,
                isForced = true,
            )
    }

    private fun moveChapter(next: Boolean) {
        val state = _state.value

        if (state.isLoading || state.error != null || if (next) !state.hasNextChapter else !state.hasPreviousChapter) {
            return
        }

        onEvent(MangaReaderEvent.Loading)
        viewModelScope.launch {
            saveMutex.withLock { saveNow() }
            val current = session

            if (current == null) {
                onEvent(MangaReaderEvent.LoadFailed(ReaderError.SESSION_FAILED))
            } else {
                val updated = saved?.let { progress -> current.withSavedProgress(progress) } ?: current
                val moved = if (next) updated.movedToNext() else updated.movedToPrevious()

                when (moved) {
                    is ReadingSessionResult.Ready -> {
                        session = moved.session
                        loadCurrentChapter()
                    }

                    is ReadingSessionResult.Failed -> {
                        onEvent(MangaReaderEvent.LoadFailed(moved.failure.toReaderError()))
                    }
                }
            }
        }
    }
}
