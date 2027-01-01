package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.ReadingProgressRecorder
import eu.kanade.tachiyomi.core.domain.MediaKind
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
import eu.kanade.tachiyomi.domain.session.withBookmark
import eu.kanade.tachiyomi.domain.session.withSavedProgress
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NextChapterPreloader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistorySession
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.downloadedAround
import eu.kanade.tachiyomi.feature.reader.shared.toReaderError
import eu.kanade.tachiyomi.feature.reader.shared.transition
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Suppress("TooManyFunctions") // The reader session's event handlers.
class MangaReaderViewModel(
    private val key: WorkKey,
    private val startChapterPath: String,
    private val services: MangaReaderServices,
) : ViewModel() {
    private val _state = MutableStateFlow(MangaReaderUiState())
    private var isOpeningAtEnd = false

    val state: StateFlow<MangaReaderUiState> = _state.asStateFlow()

    private val kind = MediaKind.MANGA
    private val content = services.content
    private var session: ReadingSession? = null

    /** The chapter the reader shows or failed to load, for its web address. */
    val currentChapterPath: String
        get() = session?.currentChapterPath ?: startChapterPath
    private var workTitle: String = ""
    private var visiblePages: IntRange? = null
    private var chapterRequestId: Long = 0L
    private var chapterLoad: Job? = null
    private val webViewRetry = WebViewReturnRetry()
    private val history = ReaderHistorySession(key = key, history = services.history)
    private val progress =
        ReaderProgressTracker(
            key = key,
            recorder =
                ReadingProgressRecorder(
                    library = services.library,
                    key = key,
                    kind = kind,
                    tracking = services.tracking,
                ),
            exitProgress = services.exitProgress,
            scope = viewModelScope,
            onRead = { chapterPath ->
                services.downloads.chapterRead(key = key, chapterPath = chapterPath)
                viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    services.markDuplicatesRead(key = key, chapterPath = chapterPath)
                }
            },
            onOpen = { chapterPath ->
                history.onOpened(chapterPath)
                services.downloads.chapterOpened(key = key, chapterPath = chapterPath)
            },
        )
    private val images =
        PageImageLoader(
            key = key,
            content = content,
            scope = viewModelScope,
            preloadSize = { services.preferences.preloadSize().get() },
            onImages = { images -> onEvent(MangaReaderEvent.PageImagesChanged(images)) },
            onFailure = { page, failure ->
                val error = failure.toReaderError()

                onEvent(
                    if (page == null) {
                        MangaReaderEvent.LoadFailed(error)
                    } else {
                        MangaReaderEvent.PageFailed(page = page, error = error)
                    },
                )
            },
        )
    private val luts =
        ReaderLutLoader(
            luts = services.luts,
            ioDispatcher = services.ioDispatcher,
            scope = viewModelScope,
            currentLut = { _state.value.lut },
            onEvent = ::onEvent,
        )

    private val pageActions =
        PageActionRunner(key = key, services = services, scope = viewModelScope, onEvent = ::onEvent)
    private val preloader =
        NextChapterPreloader(
            key = key,
            content = content,
            prefetch = { chapterPath, origin ->
                content.prefetchMangaChapter(key = key, chapterPath = chapterPath, origin = origin)
            },
        )

    init {
        openSession()
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod") // One flat branch per event; each family has its own handler.
    fun onEvent(event: MangaReaderEvent) {
        val before = _state.value

        _state.update { it.reduce(event) }
        luts.handle(event)
        saveZonesIntro(before)

        when (event) {
            is MangaReaderViewerEvent -> {
                onViewerEvent(before = before, event = event)
            }

            is MangaReaderEvent.PageImagesChanged -> {
                recordIfShown(before)
            }

            is MangaReaderEvent.VisiblePagesChanged -> {
                visiblePages = event.first..maxOf(a = event.first, b = event.last)
                decodeShownPages()
            }

            is MangaReaderEvent.PagePrefetchRequested -> {
                images.prefetch(event.index)
            }

            is MangaReaderEvent.PageRetryRequested -> {
                images.retry(event.page)
            }

            is MangaReaderEvent.Tapped -> {
                onEvent(MangaReaderEvent.ActionRequested(_state.value.tapAction(x = event.x, y = event.y)))
            }

            MangaReaderEvent.PauseRequested -> {
                // J2K stops hands-free reading whenever the reader pauses.
                onEvent(MangaReaderEvent.AutomationStopped)
                progress.saveOnExit()
                history.onPaused()
            }

            is MangaReaderEvent.ImageSettingChanged -> {
                decodeShownPages()
                viewModelScope.launch(services.ioDispatcher) { services.preferences.save(event.change) }
            }

            is MangaReaderEvent.DisplaySettingChanged -> {
                viewModelScope.launch(services.ioDispatcher) { services.preferences.save(event.change) }
            }

            is MangaReaderEvent.ColorSettingChanged -> {
                viewModelScope.launch(services.ioDispatcher) { services.preferences.save(event.change) }
            }

            is MangaReaderEvent.AutomationSettingChanged -> {
                viewModelScope.launch(services.ioDispatcher) { services.preferences.save(event.change) }
            }

            MangaReaderEvent.DoublePageShiftToggled,
            is MangaReaderEvent.LandscapeChanged,
            -> {
                decodeShownPages()
            }

            MangaReaderEvent.NextChapterRequested -> {
                moveChapter(next = true)
            }

            MangaReaderEvent.PreviousChapterRequested -> {
                moveChapter(next = false)
            }

            MangaReaderEvent.PreviousChapterEndRequested -> {
                moveChapter(next = false, isAtEnd = true)
            }

            is MangaReaderEvent.ChapterPicked -> {
                moveChapter(next = true, path = event.path)
            }

            is MangaReaderEvent.ChapterBookmarkToggled -> {
                toggleBookmark(event.path)
            }

            is MangaReaderEvent.ChapterBookmarkColored -> {
                setBookmark(path = event.path, isBookmarked = true, color = event.color)
            }

            MangaReaderEvent.ReloadRequested -> {
                reloadInPlace()
            }

            is MangaReaderEvent.ChapterListVisibilityChanged -> {}

            is MangaReaderRetryEvent -> {
                if (event == MangaReaderEvent.Resumed) history.onResumed()
                webViewRetry.handle(event = event, hasError = before.error != null, reload = ::reload)
            }

            is MangaReaderPageEvent -> {
                pageActions.handle(before = before, event = event, chapter = session?.currentChapter)
            }

            MangaReaderEvent.Loading,
            is MangaReaderEvent.SettingsLoaded,
            is MangaReaderEvent.ChapterLoaded,
            is MangaReaderEvent.LoadFailed,
            is MangaReaderEvent.PageFailed,
            is MangaReaderLutEvent,
            MangaReaderEvent.AutomationToggled,
            MangaReaderEvent.AutomationStopped,
            MangaReaderEvent.TapZonesDismissed,
            MangaReaderEvent.EntryClicked,
            MangaReaderEvent.ReaderSettingsClicked,
            -> {}
        }
    }

    // Each kind of viewer introduces its tap zones once.
    private fun saveZonesIntro(before: MangaReaderUiState) {
        val now = _state.value.settings
        val isPagerDone = before.settings.isPagerZonesIntroPending && !now.isPagerZonesIntroPending
        val isStripDone = before.settings.isStripZonesIntroPending && !now.isStripZonesIntroPending

        if (!isPagerDone && !isStripDone) return

        viewModelScope.launch(services.ioDispatcher) {
            if (isPagerDone) services.preferences.showNavigationOverlayNewUser().set(false)
            if (isStripDone) services.preferences.showNavigationOverlayNewUserWebtoon().set(false)
        }
    }

    private fun onViewerEvent(
        before: MangaReaderUiState,
        event: MangaReaderViewerEvent,
    ) {
        when (event) {
            is MangaReaderEvent.PageShown -> {
                decodeShownPages()
                recordIfShown(before)
                requestPreload()
            }

            is MangaReaderEvent.TransitionShown -> {
                requestPreload()
                skipTransition(event.side)
            }

            is MangaReaderEvent.ActionRequested -> {
                when (before.navigationTarget(event.action)) {
                    NavigationTarget.NextChapter -> moveChapter(next = true)

                    NavigationTarget.PreviousChapter -> moveChapter(next = false)

                    NavigationTarget.PreviousChapterEnd -> moveChapter(next = false, isAtEnd = true)

                    NavigationTarget.None,
                    NavigationTarget.ToggleMenu,
                    is NavigationTarget.Item,
                    is NavigationTarget.Scroll,
                    -> Unit
                }
            }

            is MangaReaderEvent.ReadingModeSelected,
            is MangaReaderEvent.OrientationSelected,
            -> {
                val flags = _state.value.viewerFlags

                decodeShownPages()
                viewModelScope.launch { services.editing.chapterSettings.setViewerFlags(key = key, flags = flags) }
            }

            is MangaReaderEvent.PageSelected,
            is MangaReaderEvent.Scrolled,
            is MangaReaderEvent.MenuVisibilityChanged,
            is MangaReaderEvent.SettingsSheetVisibilityChanged,
            -> {}
        }
    }

    private fun skipTransition(side: TransitionSide) {
        val state = _state.value
        val transition = if (side == TransitionSide.NEXT) state.nextTransition else state.previousTransition
        val isSkipped = !state.settings.isTransitionAlwaysShown && transition?.missingChapters == 0

        if (isSkipped && transition.toTitle != null) {
            moveChapter(next = side == TransitionSide.NEXT, isAtEnd = side == TransitionSide.PREVIOUS)
        }
    }

    private fun decodeShownPages() {
        // The shown page first, then the next and previous ones, or every page a long strip shows.
        val state = _state.value
        val current = state.currentPage
        val visible = visiblePages?.takeUnless { state.readingMode.isPaged } ?: current..current
        // A spread decodes both of its pages before the neighbors.
        val pages =
            listOf(current) + listOfNotNull(state.companionPage) + visible +
                listOf(maxOf(a = visible.last, b = state.companionPage ?: 0) + 1, visible.first - 1)

        if (!state.isLoading && state.error == null) images.show(pages)
    }

    private fun recordIfShown(before: MangaReaderUiState) {
        val state = _state.value
        val chapterPath = session?.currentChapterPath
        val isNewlyShown = before.bitmap == null || before.currentPage != state.currentPage

        if (chapterPath != null && state.bitmap != null && isNewlyShown) {
            progress.record(
                chapterPath = chapterPath,
                page = state.currentPage,
                isEnd = state.currentPage == state.pages.lastIndex || state.companionPage == state.pages.lastIndex,
            )
            requestPreload()
        }
    }

    private fun requestPreload() {
        val state = _state.value
        val isPreloadAllowed = !state.isLoading && state.error == null && state.hasNextChapter
        val isAtEnd = state.currentPage == state.pages.lastIndex || state.shownTransition == TransitionSide.NEXT

        if (!isPreloadAllowed) return

        preloader.request(
            scope = viewModelScope,
            session = session,
            position = state.currentPage.toLong(),
            contentLength = state.pages.size,
            isTransitionVisible = isAtEnd,
        )
    }

    // Retry reloads the chapter, or reopens the entry when the session itself failed to open.
    private fun reload() {
        if (session == null) openSession() else loadCurrentChapter()
    }

    private fun reloadInPlace() {
        viewModelScope.launch {
            // The chapter opens again where its stored progress says, so the shown page is stored first.
            progress.saveNow()?.let { saved -> session = session?.withSavedProgress(saved) }
            reload()
        }
    }

    private fun openSession() {
        onEvent(MangaReaderEvent.Loading)
        viewModelScope.launch {
            val settings = withContext(services.ioDispatcher) { MangaReaderSettings.read(services.preferences) }
            val entry = services.library.getWork(key)
            val metadata = services.library.getWorkMetadata(key)
            val stored = metadata?.viewerFlags ?: 0
            val flags =
                openingViewerFlags(
                    stored = stored,
                    chapters = entry?.chapters.orEmpty(),
                    genres = metadata?.genres.orEmpty(),
                    sourceName = services.sourceNames.sourceName(key.sourceId),
                    defaultMode = settings.defaultReadingMode,
                )

            if (entry != null && flags != stored) {
                services.editing.chapterSettings.setViewerFlags(key = key, flags = flags)
            }

            onEvent(MangaReaderEvent.SettingsLoaded(settings = settings, viewerFlags = flags))

            val customTitle =
                services.editing.custom
                    .info(key = key, withCover = false)
                    ?.title
            val all = entry?.chapters.orEmpty()
            val chapters =
                all.shownOnly(
                    metadata = metadata,
                    preferences = services.preferences,
                    keep = startChapterPath,
                    isFilterSkipped = settings.isFilteredSkipped,
                ) { chapter ->
                    content.isChapterDownloaded(key = key, chapterPath = chapter.path)
                }

            val opened =
                entry?.let { found ->
                    workTitle = customTitle ?: found.work.title
                    openReadingSession(
                        kind = kind,
                        chapters = chapters,
                        currentChapterPath = startChapterPath,
                        isReadSkipped = settings.isReadSkipped,
                        isDuplicateSkipped = settings.isDuplicateSkipped,
                    )
                }

            when (opened) {
                null -> {
                    onEvent(MangaReaderEvent.LoadFailed(ReaderError.ENTRY_MISSING))
                }

                is ReadingSessionResult.Failed -> {
                    onEvent(MangaReaderEvent.LoadFailed(opened.failure.toReaderError(), title = workTitle))
                }

                is ReadingSessionResult.Ready -> {
                    session = opened.session
                    loadCurrentChapter()
                }
            }
        }
    }

    private fun toggleBookmark(path: String) {
        val chapter = _state.value.chapterList.firstOrNull { it.path == path } ?: return

        setBookmark(path = path, isBookmarked = !chapter.isBookmarked, color = chapter.bookmarkColor)
    }

    private fun setBookmark(
        path: String,
        isBookmarked: Boolean,
        color: Int,
    ) {
        // Shown before it is stored, so a second tap right after the first one undoes it. The next chapter takes its
        // list from the session.
        session?.let { current ->
            val marked = current.withBookmark(chapterPath = path, isBookmarked = isBookmarked, color = color)

            session = marked
            _state.update { state -> state.copy(chapterList = marked.orderedChapters) }
        }

        viewModelScope.launch {
            services.chapters.setChapterBookmark(
                key = key,
                chapterPath = path,
                isBookmarked = isBookmarked,
                bookmarkColor = color,
            )
        }
    }

    private fun loadCurrentChapter() {
        val current = session ?: return

        _state.update { state ->
            state.copy(chapterList = current.orderedChapters, currentChapterPath = current.currentChapterPath)
        }

        val chapter = current.currentChapter
        val requestId = ++chapterRequestId

        chapterLoad?.cancel()
        clearImages()
        preloader.reset()
        visiblePages = null
        onEvent(MangaReaderEvent.Loading)
        chapterLoad =
            viewModelScope.launch {
                val result = content.mangaPageNames(key = key, chapterPath = chapter.path)
                val downloaded = services.downloads.downloadedAround(key = key, session = current)

                if (requestId == chapterRequestId && session?.currentChapterPath == chapter.path) {
                    onChapterNames(current = current, result = result, downloaded = downloaded)
                }
            }
    }

    private fun onChapterNames(
        current: ReadingSession,
        result: ChapterContentResult<List<String>>,
        downloaded: Set<String>,
    ) {
        val chapter = current.currentChapter
        val pages = (result as? ChapterContentResult.Ready)?.content.orEmpty()
        val resumed =
            if (pages.isEmpty()) null else resumePosition(chapter = chapter, kind = kind, contentLength = pages.size)

        val page =
            (resumed as? ResumePositionResult.Ready)?.run {
                if (isOpeningAtEnd) pages.lastIndex else position.index.toInt()
            }

        when {
            result is ChapterContentResult.Failed -> {
                failChapter(current = current, error = result.reason.toReaderError(), detail = result.detail)
            }

            page == null -> {
                val error = if (pages.isEmpty()) ReaderError.CONTENT_EMPTY else ReaderError.SESSION_FAILED

                failChapter(current = current, error = error)
            }

            else -> {
                isOpeningAtEnd = false
                progress.open(chapter = chapter, page = page)
                images.open(chapterPath = chapter.path, names = pages)
                onEvent(
                    MangaReaderEvent.ChapterLoaded(
                        title = workTitle,
                        chapterTitle = chapter.title,
                        pages = pages,
                        page = page,
                        hasPreviousChapter = current.previousChapter != null,
                        hasNextChapter = current.nextChapter != null,
                        previousTransition = current.transition(TransitionSide.PREVIOUS, downloaded),
                        nextTransition = current.transition(TransitionSide.NEXT, downloaded),
                    ),
                )
                decodeShownPages()
            }
        }
    }

    private fun failChapter(
        current: ReadingSession,
        error: ReaderError,
        detail: String? = null,
    ) = onEvent(
        MangaReaderEvent.LoadFailed(
            error = error,
            detail = detail,
            title = workTitle,
            chapterTitle = current.currentChapter.title,
            hasPreviousChapter = current.previousChapter != null,
            hasNextChapter = current.nextChapter != null,
        ),
    )

    private fun clearImages() {
        images.open(chapterPath = null, names = emptyList())
    }

    // [path] jumps to a chapter picked in the chapter list instead of the next or previous one.
    @Suppress("CyclomaticComplexMethod")
    private fun moveChapter(
        next: Boolean,
        path: String? = null,
        isAtEnd: Boolean = false,
    ) {
        val state = _state.value
        val isAvailable =
            when {
                path != null -> path != session?.currentChapterPath
                next -> state.hasNextChapter
                else -> state.hasPreviousChapter
            }

        if (state.isLoading || !isAvailable) return

        preloader.reset()
        clearImages()
        onEvent(MangaReaderEvent.Loading)
        viewModelScope.launch {
            val saved = progress.saveNow()
            val current = session

            if (current == null) {
                onEvent(MangaReaderEvent.LoadFailed(ReaderError.SESSION_FAILED))
            } else {
                val updated = saved?.let { stored -> current.withSavedProgress(stored) } ?: current

                val moved =
                    when {
                        path != null -> updated.movedTo(path)
                        next -> updated.movedToNext()
                        else -> updated.movedToPrevious()
                    }

                when (moved) {
                    is ReadingSessionResult.Ready -> {
                        session = moved.session
                        isOpeningAtEnd = isAtEnd
                        loadCurrentChapter()
                    }

                    is ReadingSessionResult.Failed -> {
                        failChapter(current = updated, error = moved.failure.toReaderError())
                    }
                }
            }
        }
    }
}
