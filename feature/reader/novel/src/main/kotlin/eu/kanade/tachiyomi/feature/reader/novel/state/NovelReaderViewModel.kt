package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.ReadingProgressRecorder
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry
import eu.kanade.tachiyomi.domain.session.ReadingSession
import eu.kanade.tachiyomi.domain.session.ReadingSessionResult
import eu.kanade.tachiyomi.domain.session.ResumePositionResult
import eu.kanade.tachiyomi.domain.session.movedTo
import eu.kanade.tachiyomi.domain.session.movedToNext
import eu.kanade.tachiyomi.domain.session.movedToPrevious
import eu.kanade.tachiyomi.domain.session.openReadingSession
import eu.kanade.tachiyomi.domain.session.resumePosition
import eu.kanade.tachiyomi.domain.session.withSavedProgress
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NextChapterPreloader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistorySession
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.downloadedAround
import eu.kanade.tachiyomi.feature.reader.shared.toReaderError
import eu.kanade.tachiyomi.feature.reader.shared.transition
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Suppress("TooManyFunctions") // The reader session's event handlers.
class NovelReaderViewModel(
    private val key: WorkKey,
    private val startChapterPath: String,
    private val services: NovelReaderServices,
) : ViewModel() {
    private val _state = MutableStateFlow(NovelReaderUiState())
    private var openingOffset: Long? = null
    private var openingAnchor: String? = null

    val state: StateFlow<NovelReaderUiState> = _state.asStateFlow()

    private val kind = MediaKind.NOVEL
    private val content = services.content
    private val seriesKey = "${key.sourceId}_${key.path}"
    private val history = ReaderHistorySession(key = key, history = services.history)
    private val progress =
        NovelProgressTracker(
            key = key,
            toStored = { path, offset -> _state.value.chapters.storedOffset(chapterPath = path, offset = offset) },
            recorder =
                ReadingProgressRecorder(
                    library = services.library,
                    key = key,
                    kind = kind,
                    tracking = services.tracking,
                ),
            exitProgress = services.exitProgress,
            scope = viewModelScope,
            onRead = { chapterPath -> services.downloads.chapterRead(key = key, chapterPath = chapterPath) },
            onOpen = { chapterPath ->
                history.onOpened(chapterPath)
                services.downloads.chapterOpened(key = key, chapterPath = chapterPath)
            },
            pagesLeft = { path, offset ->
                _state.value.chapters
                    .firstOrNull { chapter -> chapter.path == path }
                    ?.let { chapter -> NovelProgress.percentLeft(offset = offset, length = chapter.text.length) }
            },
        )
    private var session: ReadingSession? = null

    // The work's stored viewer flags; only their orientation bits change here, the rest belongs to other readers.
    private var viewerFlags = 0
    private val webViewRetry = WebViewReturnRetry()

    /** The chapter the reader shows or failed to load, for its web address. */
    val currentChapterPath: String
        get() = session?.currentChapterPath ?: startChapterPath
    private var workTitle: String = ""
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

    // Parsing runs on the IO dispatcher, off the main thread, like the loading before it.
    private val loadChapter: suspend (Chapter) -> ChapterContentResult<NovelChapterText> = { chapter ->
        content.novelChapterText(
            key = key,
            chapter = chapter,
            dispatcher = services.ioDispatcher,
            highlights = _state.value.tools.highlights,
        )
    }

    private val window =
        NovelChapterWindowLoader(
            loadChapter = loadChapter,
            scope = viewModelScope,
            state = { _state.value },
            session = { session },
            onEvent = ::onEvent,
        )

    private val tools =
        NovelTextTools(
            key = key,
            store = services.highlights,
            scope = viewModelScope,
            state = { _state.value },
            onEvent = ::onEvent,
            openChapter = { path, offset, anchor ->
                moveChapter(offset = offset, anchor = anchor) { current -> current.movedTo(path) }
            },
        )

    private val fontFiles =
        NovelFontActions(
            files = services.fonts,
            ioDispatcher = services.ioDispatcher,
            scope = viewModelScope,
            onEvent = ::onEvent,
        )

    private val textLength: Int
        get() = _state.value.text.length

    init {
        viewModelScope.launch {
            val settings =
                withContext(services.ioDispatcher) {
                    NovelReaderSettings.read(preferences = services.preferences, seriesKey = seriesKey)
                }

            val fonts = withContext(services.ioDispatcher) { services.fonts.fonts() }

            viewerFlags = services.library.getWorkMetadata(key)?.viewerFlags ?: 0
            onEvent(NovelFontEvent.FontsLoaded(fonts))
            onEvent(
                NovelReaderEvent.SettingsLoaded(
                    settings.copy(seriesOrientation = ReaderOrientation.fromFlag(viewerFlags)),
                ),
            )
            openSession()
        }
    }

    private fun exportImage(event: NovelReaderToolEvent.ImageExportRequested) {
        val workTitle = _state.value.title

        viewModelScope.launch {
            val outcome =
                if (event.isShare) {
                    services.images
                        .share(source = event.source, workTitle = workTitle)
                        ?.let(NovelImageOutcome::ReadyToShare)
                        ?: NovelImageOutcome.Failed
                } else if (services.images.save(source = event.source, workTitle = workTitle)) {
                    NovelImageOutcome.Saved
                } else {
                    NovelImageOutcome.Failed
                }

            onEvent(NovelReaderToolEvent.ImageExported(outcome))
        }
    }

    private fun onPause() {
        progress.saveOnExit()
        history.onPaused()
    }

    private fun onWebViewEvent(
        event: NovelReaderWebViewEvent,
        hasError: Boolean,
    ) {
        if (event == NovelReaderEvent.Resumed) history.onResumed()

        webViewRetry.handle(event, hasError = hasError, retry = ::onEvent)
    }

    @Suppress("CyclomaticComplexMethod") // One short branch per event.
    fun onEvent(event: NovelReaderEvent) {
        val before = _state.value
        val hasNext = before.hasNextChapter
        val hasPrevious = before.hasPreviousChapter

        _state.update { it.reduce(event) }

        when (event) {
            is NovelReaderEvent.OffsetShown -> onOffsetShown(event)

            NovelReaderEvent.EndReached -> onEndReached()

            NovelReaderEvent.StartReached -> window.prependPrevious()

            NovelReaderEvent.ContentFitsViewport -> onContentFits()

            NovelReaderEvent.AppendRetried -> window.appendNext()

            NovelReaderEvent.PauseRequested -> onPause()

            NovelReaderEvent.RetryRequested -> if (session == null) openSession() else loadCurrentChapter()

            is NovelReaderWebViewEvent -> onWebViewEvent(event, hasError = before.error != null)

            NovelReaderEvent.NextChapterRequested -> moveChapter(isAllowed = hasNext) { it.movedToNext() }

            NovelReaderEvent.PreviousChapterRequested -> moveChapter(isAllowed = hasPrevious) { it.movedToPrevious() }

            NovelReaderEvent.PreviousChapterEndRequested -> openPreviousAtEnd()

            is NovelReaderEvent.BookmarkToggled -> toggleBookmark(event)

            // The position is saved first, as for a chapter change, so the chapter opens where it was.
            NovelReaderEvent.ReloadRequested -> moveChapter { current -> ReadingSessionResult.Ready(current) }

            is NovelReaderToolEvent.ImageExportRequested -> exportImage(event)

            is NovelReaderToolEvent -> tools.handle(event)

            is NovelFontEvent -> if (fontFiles.handle(event)) saveSettings(before = before.settings)

            is NovelReaderEvent.SettingsChanged,
            is NovelReaderEvent.ReadingModeSelected,
            -> saveSettings(before = before.settings)

            NovelReaderEvent.Loading,
            is NovelReaderEvent.SettingsLoaded,
            is NovelReaderEvent.ChapterLoaded,
            is NovelReaderEvent.LoadFailed,
            NovelReaderEvent.AppendStarted,
            is NovelReaderEvent.ChapterAppended,
            is NovelReaderEvent.AppendFailed,
            is NovelReaderEvent.ChapterPrepended,
            is NovelReaderEvent.CurrentChapterChanged,
            is NovelReaderEvent.ProgressSelected,
            is NovelReaderEvent.PageShown,
            NovelReaderEvent.MenuToggled,
            is NovelReaderEvent.SettingsSheetVisibilityChanged,
            NovelReaderEvent.AutoScrollToggled,
            NovelReaderEvent.AutoScrollStopped,
            NovelReaderEvent.EntryClicked,
            NovelReaderEvent.ReaderSettingsClicked,
            is NovelReaderEvent.PageTurnRequested,
            -> Unit
        }
    }

    private fun saveSettings(before: NovelReaderSettings) {
        val settings = _state.value.settings

        if (settings == before) return

        if (settings.seriesOrientation != before.seriesOrientation) {
            viewerFlags = ReaderOrientation.withOrientation(viewerFlags, settings.seriesOrientation)

            val flags = viewerFlags

            viewModelScope.launch { services.editing.chapterSettings.setViewerFlags(key = key, flags = flags) }
        }

        viewModelScope.launch(services.ioDispatcher) {
            settings.write(preferences = services.preferences, seriesKey = seriesKey)
        }
    }

    private fun onOffsetShown(event: NovelReaderEvent.OffsetShown) {
        val state = _state.value
        val path = event.chapterPath ?: state.currentChapterPath

        if (!state.isReady) return

        if (path == state.currentChapterPath) {
            val offset = event.offset.coerceIn(minimumValue = 0L, maximumValue = textLength.toLong())

            progress.record(chapterPath = path, offset = offset, isEnd = false)
            requestPreload(position = event.offset, isTransitionVisible = false)
        } else {
            onScrolledIntoChapter(chapterPath = path, offset = event.offset)
        }
    }

    private fun onEndReached() {
        val state = _state.value

        if (!state.isReady) return

        // In the continuous mode the end of the window can be a short chapter after the one being read.
        if (state.chapters.lastOrNull()?.path == state.currentChapterPath) {
            progress.record(chapterPath = state.currentChapterPath, offset = textLength.toLong(), isEnd = true)
            requestPreload(position = textLength.toLong(), isTransitionVisible = true)
        }

        window.appendNext()
    }

    private fun onContentFits() {
        if (textLength > 0) requestPreload(position = textLength.toLong(), isTransitionVisible = true)

        window.appendNext()
    }

    private fun requestPreload(
        position: Long,
        isTransitionVisible: Boolean,
    ) {
        val state = _state.value
        val isPreloadAllowed = state.isReady && state.hasNextChapter

        if (!isPreloadAllowed) return

        preloader.request(
            scope = viewModelScope,
            session = session,
            position = position,
            contentLength = textLength,
            isTransitionVisible = isTransitionVisible,
        )
    }

    private fun toggleBookmark(event: NovelReaderEvent.BookmarkToggled) {
        val contents = _state.value.tools.contents
        val entry = contents.firstOrNull { item -> item.chapterPath == event.path } ?: return
        val isBookmarked = event.color != null || !entry.isBookmarked
        val color = event.color ?: entry.bookmarkColor

        viewModelScope.launch {
            services.chapters.setChapterBookmark(
                key = key,
                chapterPath = event.path,
                isBookmarked = isBookmarked,
                bookmarkColor = color,
            )
            _state.update { state ->
                state.withTools {
                    copy(
                        contents =
                            contents.map { item ->
                                if (item.chapterPath == event.path) {
                                    item.copy(isBookmarked = isBookmarked, bookmarkColor = color)
                                } else {
                                    item
                                }
                            },
                    )
                }
            }
        }
    }

    private fun openSession() {
        onEvent(NovelReaderEvent.Loading)
        viewModelScope.launch {
            val entry = services.library.getWork(key)

            if (entry == null) {
                onEvent(NovelReaderEvent.LoadFailed(ReaderError.ENTRY_MISSING))
            } else {
                val custom = services.editing.custom.info(key = key, withCover = false)

                workTitle = custom?.title ?: entry.work.title
                tools.load()

                when (
                    val opened =
                        openReadingSession(
                            kind = kind,
                            chapters = entry.chapters,
                            currentChapterPath = startChapterPath,
                        )
                ) {
                    is ReadingSessionResult.Failed -> {
                        onEvent(NovelReaderEvent.LoadFailed(opened.failure.toReaderError(), title = workTitle))
                    }

                    is ReadingSessionResult.Ready -> {
                        session = opened.session
                        onEvent(NovelReaderToolEvent.ContentsLoaded(opened.session.contents()))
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
        window.cancel()
        preloader.reset()
        onEvent(NovelReaderEvent.Loading)
        chapterLoad =
            viewModelScope.launch {
                val result = loadChapter(chapter)
                val downloaded = services.downloads.downloadedAround(key = key, session = current)

                if (requestId == chapterRequestId && session?.currentChapterPath == chapter.path) {
                    onChapterText(current = current, result = result, downloaded = downloaded)
                }
            }
    }

    private fun onChapterText(
        current: ReadingSession,
        result: ChapterContentResult<NovelChapterText>,
        downloaded: Set<String>,
    ) {
        val chapter = current.currentChapter
        val shown =
            (result as? ChapterContentResult.Ready)?.run {
                content.takeIf { loaded -> loaded.text.isNotBlank() }
            }

        // A link opens its chapter at the anchor it names, which only the parsed document knows.
        val anchored = openingAnchor?.let { anchor -> shown?.anchor(anchor) }
        val requested = openingOffset ?: anchored?.let { offset -> shown?.storedOffset(offset.toLong()) }
        // Saved progress, and an offset asked for by a highlight, point into the flat text, which may be longer.
        val stored =
            shown?.let { loaded ->
                val length = loaded.storedOffset(loaded.text.length.toLong())

                requested?.coerceIn(minimumValue = 0L, maximumValue = length)
                    ?: resumedOffset(chapter = chapter, kind = kind, length = length.toInt())
            }

        openingOffset = null
        openingAnchor = null

        when {
            result is ChapterContentResult.Failed -> {
                failChapter(current = current, error = result.reason.toReaderError(), detail = result.detail)
            }

            shown == null -> {
                failChapter(current = current, error = ReaderError.CONTENT_EMPTY)
            }

            stored == null -> {
                failChapter(current = current, error = ReaderError.SESSION_FAILED)
            }

            else -> {
                val offset =
                    shown.shownOffset(stored).coerceIn(minimumValue = 0L, maximumValue = shown.text.length.toLong())

                onEvent(
                    NovelReaderEvent.ChapterLoaded(
                        title = workTitle,
                        chapter = shown,
                        initialOffset = offset,
                        hasPreviousChapter = current.previousChapter != null,
                        hasNextChapter = current.nextChapter != null,
                        nextTransition = current.transition(side = TransitionSide.NEXT, downloaded = downloaded),
                    ),
                )
                // After the chapter is in the state, so the tracker stores its offset as a flat-text offset.
                progress.open(chapter = chapter, offset = offset)
            }
        }
    }

    private fun onScrolledIntoChapter(
        chapterPath: String,
        offset: Long,
    ) {
        val current = session ?: return
        val visible = current.visibleChapters
        val from = visible.indexOfFirst { chapter -> chapter.path == current.currentChapterPath }
        val to = visible.indexOfFirst { chapter -> chapter.path == chapterPath }
        val moved = (current.movedTo(chapterPath) as? ReadingSessionResult.Ready)?.session

        if (moved == null || to < 0) return

        val isForward = to > from

        // J2K marks a chapter read once the continuous reader scrolls past its end.
        progress.leave(
            offset = if (isForward) textLength.toLong() else _state.value.offset,
            isEnd = isForward,
            next = moved.currentChapter,
            nextOffset = offset,
        ) { stored -> session = session?.withSavedProgress(stored) }

        session = moved
        preloader.reset()
        onEvent(
            NovelReaderEvent.CurrentChapterChanged(
                chapterPath = chapterPath,
                offset = offset,
                hasPreviousChapter = moved.previousChapter != null,
                hasNextChapter = moved.nextChapter != null,
                // The continuous mode shows it only after the last chapter, which has no download to mark.
                nextTransition = moved.transition(side = TransitionSide.NEXT, downloaded = emptySet()),
            ),
        )
        progress.record(chapterPath = chapterPath, offset = offset, isEnd = false)
    }

    private fun failChapter(
        current: ReadingSession,
        error: ReaderError,
        detail: String? = null,
    ) = onEvent(
        NovelReaderEvent.LoadFailed(
            error = error,
            detail = detail,
            title = workTitle,
            chapterTitle = current.currentChapter.title,
            hasPreviousChapter = current.previousChapter != null,
            hasNextChapter = current.nextChapter != null,
        ),
    )

    private fun openPreviousAtEnd() {
        moveChapter(isAllowed = _state.value.hasPreviousChapter, offset = Long.MAX_VALUE) { current ->
            current.movedToPrevious()
        }
    }

    private fun moveChapter(
        isAllowed: Boolean = true,
        offset: Long? = null,
        anchor: String? = null,
        target: (ReadingSession) -> ReadingSessionResult,
    ) {
        if (_state.value.isLoading || !isAllowed) return

        preloader.reset()
        window.cancel()
        onEvent(NovelReaderEvent.Loading)
        viewModelScope.launch {
            val stored = progress.saveNow()
            val current = session

            if (current == null) {
                onEvent(NovelReaderEvent.LoadFailed(ReaderError.SESSION_FAILED))
            } else {
                val updated = stored?.let { saved -> current.withSavedProgress(saved) } ?: current

                when (val moved = target(updated)) {
                    is ReadingSessionResult.Ready -> {
                        session = moved.session
                        openingOffset = offset
                        openingAnchor = anchor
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

private fun ReadingSession.contents(): List<NovelTocEntry> =
    visibleChapters.map { chapter ->
        NovelTocEntry(
            chapterPath = chapter.path,
            title = chapter.title,
            scanlator = chapter.scanlator,
            dateUpload = chapter.dateUpload,
            isRead = chapter.isRead,
            isBookmarked = chapter.isBookmarked,
            bookmarkColor = chapter.bookmarkColor,
        )
    }

private fun resumedOffset(
    chapter: Chapter,
    kind: MediaKind,
    length: Int,
): Long? =
    when (val resumed = resumePosition(chapter = chapter, kind = kind, contentLength = length)) {
        is ResumePositionResult.Failed -> null
        is ResumePositionResult.Ready -> (resumed.position as? ReadingPosition.Text)?.index
    }
