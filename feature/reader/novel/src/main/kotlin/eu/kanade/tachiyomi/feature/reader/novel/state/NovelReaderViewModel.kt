package eu.kanade.tachiyomi.feature.reader.novel.state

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
import eu.kanade.tachiyomi.feature.reader.shared.NextChapterPreloader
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

class NovelReaderViewModel(
    private val key: WorkKey,
    private val startChapterPath: String,
    private val library: LibraryRepository,
    private val content: ReaderContentLoader,
    private val exitProgress: ReaderExitProgress,
) : ViewModel() {
    private val _state = MutableStateFlow(NovelReaderUiState())

    val state: StateFlow<NovelReaderUiState> = _state.asStateFlow()

    private val kind = MediaKind.NOVEL
    private val recorder = ReadingProgressRecorder(library = library, key = key, kind = kind)
    private val saveMutex = Mutex()
    private var session: ReadingSession? = null
    private var workTitle: String = ""
    private var saved: ProgressSnapshot? = null
    private var currentCandidate: ProgressSnapshot? = null
    private var isCurrentAtEnd: Boolean = false
    private var textLength: Int = 0
    private var chapterRequestId: Long = 0L
    private var chapterLoad: Job? = null
    private val preloader =
        NextChapterPreloader(
            key = key,
            content = content,
            prefetch = { chapterPath, origin ->
                content.prefetchNovelChapter(key = key, chapterPath = chapterPath, origin = origin)
            },
        )

    init {
        openSession(chapterPath = startChapterPath)
    }

    fun onEvent(event: NovelReaderEvent) {
        _state.update { it.reduce(event) }

        when (event) {
            is NovelReaderEvent.OffsetShown -> {
                val state = _state.value

                if (!state.isLoading && state.error == null) {
                    recordOffset(offset = event.offset, end = false)
                }

                requestPreload(position = event.offset, isTransitionVisible = false)
            }

            NovelReaderEvent.EndReached -> {
                val state = _state.value

                if (!state.isLoading && state.error == null) {
                    recordOffset(offset = textLength.toLong(), end = true)
                }

                requestPreload(position = textLength.toLong(), isTransitionVisible = true)
            }

            NovelReaderEvent.ContentFitsViewport -> {
                if (textLength > 0) {
                    requestPreload(position = textLength.toLong(), isTransitionVisible = true)
                }
            }

            NovelReaderEvent.PauseRequested -> {
                forceSave()
            }

            NovelReaderEvent.NextChapterRequested -> {
                moveChapter(next = true)
            }

            NovelReaderEvent.PreviousChapterRequested -> {
                moveChapter(next = false)
            }

            NovelReaderEvent.Loading,
            is NovelReaderEvent.ChapterLoaded,
            is NovelReaderEvent.LoadFailed,
            -> {}
        }
    }

    private fun requestPreload(
        position: Long,
        isTransitionVisible: Boolean,
    ) {
        val state = _state.value
        val isPreloadAllowed = !state.isLoading && state.error == null && state.hasNextChapter

        if (!isPreloadAllowed) return

        preloader.request(
            scope = viewModelScope,
            session = session,
            position = position,
            contentLength = textLength,
            isTransitionVisible = isTransitionVisible,
        )
    }

    private fun openSession(chapterPath: String) {
        viewModelScope.launch {
            val entry = library.getWork(key)

            if (entry == null) {
                onEvent(NovelReaderEvent.LoadFailed(ReaderError.ENTRY_MISSING))
            } else {
                workTitle = entry.work.title

                when (
                    val opened =
                        openReadingSession(kind = kind, chapters = entry.chapters, currentChapterPath = chapterPath)
                ) {
                    is ReadingSessionResult.Failed -> {
                        onEvent(NovelReaderEvent.LoadFailed(opened.failure.toReaderError()))
                    }

                    is ReadingSessionResult.Ready -> {
                        session = opened.session
                        loadCurrentChapter()
                    }
                }
            }
        }
    }

    private fun loadCurrentChapter() {
        val current = session ?: return
        val chapter = current.currentChapter
        val requestId = ++chapterRequestId

        chapterLoad?.cancel()
        preloader.reset()
        textLength = 0
        onEvent(NovelReaderEvent.Loading)
        chapterLoad =
            viewModelScope.launch {
                val result = content.novelText(key = key, chapterPath = chapter.path)

                if (requestId == chapterRequestId && session?.currentChapterPath == chapter.path) {
                    onChapterText(chapter = chapter, current = current, result = result)
                }
            }
    }

    private fun onChapterText(
        chapter: Chapter,
        current: ReadingSession,
        result: ChapterContentResult<String>,
    ) {
        when (result) {
            is ChapterContentResult.Failed -> {
                onEvent(NovelReaderEvent.LoadFailed(result.reason.toReaderError()))
            }

            is ChapterContentResult.Ready -> {
                val offset =
                    if (result.content.isBlank()) {
                        null
                    } else {
                        resumedOffset(chapter = chapter, length = result.content.length)
                    }

                if (offset == null) {
                    val error =
                        if (result.content.isBlank()) ReaderError.CONTENT_EMPTY else ReaderError.SESSION_FAILED

                    onEvent(NovelReaderEvent.LoadFailed(error))
                } else {
                    textLength = result.content.length
                    saved =
                        ProgressSnapshot(
                            chapterPath = chapter.path,
                            position = chapter.position,
                            isRead = chapter.isRead,
                        )
                    currentCandidate =
                        ProgressSnapshot(
                            chapterPath = chapter.path,
                            position = ReadingPosition.Text(offset),
                            isRead = false,
                        )
                    isCurrentAtEnd = false
                    onEvent(
                        NovelReaderEvent.ChapterLoaded(
                            title = workTitle,
                            chapterTitle = chapter.title,
                            text = result.content,
                            initialOffset = offset,
                            hasPreviousChapter = current.previousChapter != null,
                            hasNextChapter = current.nextChapter != null,
                        ),
                    )
                }
            }
        }
    }

    private fun resumedOffset(
        chapter: Chapter,
        length: Int,
    ): Long? =
        when (val resumed = resumePosition(chapter = chapter, kind = kind, contentLength = length)) {
            is ResumePositionResult.Failed -> {
                null
            }

            is ResumePositionResult.Ready -> {
                val position = resumed.position

                if (position is ReadingPosition.Text) position.index else null
            }
        }

    private fun recordOffset(
        offset: Long,
        end: Boolean,
    ) {
        val chapter = session?.currentChapter ?: return
        val candidate =
            ProgressSnapshot(
                chapterPath = chapter.path,
                position = ReadingPosition.Text(offset.coerceIn(minimumValue = 0L, maximumValue = textLength.toLong())),
                isRead = false,
            )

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

        exitProgress.save(
            key = key,
            progress = candidate.copy(isRead = candidate.isRead || isCurrentAtEnd),
            previous = saved,
        )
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

        preloader.reset()
        onEvent(NovelReaderEvent.Loading)
        viewModelScope.launch {
            saveMutex.withLock { saveNow() }
            val current = session

            if (current == null) {
                onEvent(NovelReaderEvent.LoadFailed(ReaderError.SESSION_FAILED))
            } else {
                val updated = saved?.let { progress -> current.withSavedProgress(progress) } ?: current
                val moved = if (next) updated.movedToNext() else updated.movedToPrevious()

                when (moved) {
                    is ReadingSessionResult.Ready -> {
                        session = moved.session
                        loadCurrentChapter()
                    }

                    is ReadingSessionResult.Failed -> {
                        onEvent(NovelReaderEvent.LoadFailed(moved.failure.toReaderError()))
                    }
                }
            }
        }
    }
}
