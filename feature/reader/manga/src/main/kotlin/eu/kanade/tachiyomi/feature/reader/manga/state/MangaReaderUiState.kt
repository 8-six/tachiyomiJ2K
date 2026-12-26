package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLut
import kotlin.math.abs

@Immutable
data class MangaReaderUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val chapterTitle: String = "",
    val pages: List<String> = emptyList(),
    val pageImages: Map<Int, ImageBitmap> = emptyMap(),
    /** The pages that could not be loaded, by index, each shown with its own retry. */
    val pageErrors: Map<Int, ReaderError> = emptyMap(),
    val currentPage: Int = 0,
    val shownTransition: TransitionSide? = null,
    val hasPreviousChapter: Boolean = false,
    val hasNextChapter: Boolean = false,
    val previousTransition: ChapterTransition? = null,
    val nextTransition: ChapterTransition? = null,
    val error: ReaderError? = null,
    val errorDetail: String? = null,
    val settings: MangaReaderSettings = MangaReaderSettings(),
    val viewerFlags: Int = 0,
    /** J2K's tap zones drawn over the pages: on first use and for every new viewer of the session. */
    val isTapZonesShown: Boolean = false,
    /** The reading mode the tap zones were last prepared for; null until the first chapter is shown. */
    val tapZonesMode: ReadingMode? = null,
    val isMenuVisible: Boolean = false,
    val isSettingsSheetVisible: Boolean = false,
    val move: ReaderMove? = null,
    val widePages: Set<Int> = emptySet(),
    val isLandscape: Boolean = false,
    val isDoublePageShifted: Boolean = false,
    val isAutomationRunning: Boolean = false,
    /** The last page change flash; the overlay shows each new [ReaderFlash.id] once. */
    val flash: ReaderFlash? = null,
    /** Page changes counted for `pref_reader_flash_interval` while the flash is on. */
    val flashCount: Int = 0,
    /** The saved colour LUT, read once it is turned on. */
    val lut: ReaderLut? = null,
    /** Why the last chosen LUT file was rejected, shown in the filter settings until another is chosen. */
    val lutProblem: CubeLutProblem? = null,
    val pageActions: PageActionsState = PageActionsState(),
    /** The session's chapters in reading order, for J2K's chapter list sheet. */
    val chapterList: List<Chapter> = emptyList(),
    val currentChapterPath: String = "",
    val isChapterListVisible: Boolean = false,
) {
    val bitmap: ImageBitmap?
        get() = pageImages[currentPage]

    /** The toolbars also stand over an error, with the ways out of it. */
    val isChromeVisible: Boolean
        get() = isMenuVisible || error != null

    /** Whether the open chapter is bookmarked, for the toolbar's menu. */
    val isChapterBookmarked: Boolean
        get() = chapterList.any { chapter -> chapter.path == currentChapterPath && chapter.isBookmarked }

    val readingMode: ReadingMode
        get() = ReadingMode.resolve(viewerFlags = viewerFlags, defaultMode = settings.defaultReadingMode)

    /** Whether the shown layout pairs pages. */
    val isDoublePage: Boolean
        get() = readingMode.isPaged && settings.pageLayout.isDouble(isLandscape)

    val orientation: ReaderOrientation
        get() = ReaderOrientation.resolve(viewerFlags = viewerFlags, defaultFlag = settings.defaultOrientation)

    /**
     * The viewer's items: pages, spreads or halves in the paged modes, pages or stacked halves in a long strip. Planned
     * once for this state: the slider, the labels and every item of the viewer read it.
     */
    val viewerPages: List<ViewerPage> by lazy {
        if (readingMode.isPaged) {
            planViewerPages(pageCount = pages.size, widePages = widePages, options = layoutOptions())
        } else {
            planStripPages(
                pageCount = pages.size,
                widePages = widePages,
                isSplitWide = settings.isWebtoonSplit,
                isRightOnTop = settings.isWebtoonDoublePageInverted,
            )
        }
    }

    /** Whether `reader_vertical_seekbar_modes` puts the page seekbar down the side in the shown reading mode. */
    val isVerticalSeekbar: Boolean
        get() = readingMode in settings.verticalSeekbarModes

    /** J2K's long strip with gaps crops with the paged preference, the gapless strips with their own. */
    val isStripBorderCropped: Boolean
        get() =
            if (readingMode == ReadingMode.CONTINUOUS_VERTICAL) {
                settings.isBorderCropped
            } else {
                settings.isWebtoonBorderCropped
            }

    val lastItem: Int
        get() = viewerPages.size + 1

    /** The viewer position: the previous chapter transition is item 0 and the next one comes after the pages. */
    val currentItem: Int
        get() =
            when (shownTransition) {
                TransitionSide.PREVIOUS -> 0
                TransitionSide.NEXT -> lastItem
                null -> itemOfPage(currentPage)
            }

    /** J2K's end of the reader: the last chapter's closing transition, where automation stops. */
    val isAtEndOfReader: Boolean
        get() = shownTransition == TransitionSide.NEXT && !hasNextChapter

    /** The other page of the spread the reader shows, which is decoded and counted as read with it. */
    val companionPage: Int?
        get() =
            (viewerPages.getOrNull(currentItem - 1) as? ViewerPage.Double)?.let { spread ->
                if (spread.left == currentPage) spread.right else spread.left
            }
}

@Suppress("LongMethod", "CyclomaticComplexMethod") // One branch per event family.
fun MangaReaderUiState.reduce(event: MangaReaderEvent): MangaReaderUiState =
    when (event) {
        MangaReaderEvent.Loading -> {
            loading()
        }

        is MangaReaderEvent.ChapterLoaded -> {
            copy(
                isLoading = false,
                error = null,
                title = event.title,
                chapterTitle = event.chapterTitle,
                pages = event.pages,
                pageImages = emptyMap(),
                pageErrors = emptyMap(),
                currentPage = event.page,
                shownTransition = null,
                hasPreviousChapter = event.hasPreviousChapter,
                hasNextChapter = event.hasNextChapter,
                previousTransition = event.previousTransition,
                nextTransition = event.nextTransition,
                move = null,
                widePages = emptySet(),
            ).withTapZones()
        }

        is MangaReaderEvent.SettingsLoaded -> {
            copy(settings = event.settings, viewerFlags = event.viewerFlags)
        }

        is MangaReaderEvent.PageImagesChanged -> {
            if (pages.isEmpty()) this else copy(pageImages = event.images, widePages = widePages + event.wideKeys())
        }

        is MangaReaderEvent.PageFailed -> {
            copy(pageErrors = pageErrors + (event.page to event.error))
        }

        is MangaReaderEvent.PageRetryRequested -> {
            copy(pageErrors = pageErrors - event.page)
        }

        MangaReaderEvent.DoublePageShiftToggled -> {
            copy(isDoublePageShifted = !isDoublePageShifted)
        }

        is MangaReaderEvent.ImageSettingChanged -> {
            copy(settings = settings.with(event.change))
        }

        is MangaReaderEvent.DisplaySettingChanged -> {
            copy(settings = settings.with(event.change))
        }

        is MangaReaderEvent.ColorSettingChanged -> {
            copy(settings = settings.with(event.change))
        }

        is MangaReaderEvent.LandscapeChanged -> {
            copy(isLandscape = event.isLandscape)
        }

        is MangaReaderEvent.LoadFailed -> {
            failed(event)
        }

        is MangaReaderAutomationEvent -> {
            reduceAutomation(event)
        }

        is MangaReaderViewerEvent -> {
            val reduced = reduceViewer(event)

            if (event is MangaReaderEvent.ReadingModeSelected) reduced.withTapZones() else reduced
        }

        MangaReaderEvent.TapZonesDismissed -> {
            copy(isTapZonesShown = false)
        }

        is MangaReaderLutEvent, is MangaReaderPageEvent -> {
            reduceOverlay(event)
        }

        is MangaReaderEvent.ChapterListVisibilityChanged -> {
            copy(isChapterListVisible = event.isVisible, isMenuVisible = isMenuVisible && !event.isVisible)
        }

        is MangaReaderEvent.ChapterPicked -> {
            copy(isChapterListVisible = false)
        }

        is MangaReaderEvent.ChapterBookmarkToggled,
        is MangaReaderEvent.ChapterBookmarkColored,
        is MangaReaderEvent.VisiblePagesChanged,
        is MangaReaderEvent.PagePrefetchRequested,
        is MangaReaderEvent.Tapped,
        MangaReaderEvent.EntryClicked,
        MangaReaderEvent.ReaderSettingsClicked,
        MangaReaderEvent.ReloadRequested,
        MangaReaderEvent.PauseRequested,
        MangaReaderEvent.PreviousChapterRequested,
        MangaReaderEvent.PreviousChapterEndRequested,
        MangaReaderEvent.NextChapterRequested,
        is MangaReaderRetryEvent,
        -> {
            this
        }
    }

private fun MangaReaderUiState.loading(): MangaReaderUiState =
    copy(
        isLoading = true,
        error = null,
        pages = emptyList(),
        pageImages = emptyMap(),
        pageErrors = emptyMap(),
        currentPage = 0,
        shownTransition = null,
        hasPreviousChapter = false,
        hasNextChapter = false,
        previousTransition = null,
        nextTransition = null,
        move = null,
        widePages = emptySet(),
        // The page indices of the sheet and the cover question belong to the chapter that is closing.
        pageActions = pageActions.copy(sheet = null, coverPage = null),
    )

private fun MangaReaderUiState.reduceViewer(event: MangaReaderViewerEvent): MangaReaderUiState =
    when (event) {
        is MangaReaderEvent.PageShown -> {
            showPage(event.index)
        }

        is MangaReaderEvent.TransitionShown -> {
            // J2K shows the menu at the end of the last chapter, where only the chrome can lead somewhere.
            val isLastChapterEnd = event.side == TransitionSide.NEXT && !hasNextChapter

            if (pages.isEmpty()) {
                this
            } else {
                copy(shownTransition = event.side, isMenuVisible = isMenuVisible || isLastChapterEnd)
            }
        }

        is MangaReaderEvent.ActionRequested -> {
            applyTarget(navigationTarget(event.action))
        }

        is MangaReaderEvent.PageSelected -> {
            selectPage(event.page)
        }

        is MangaReaderEvent.Scrolled -> {
            if (isMenuVisible && abs(event.delta) > settings.hideThreshold) copy(isMenuVisible = false) else this
        }

        is MangaReaderEvent.MenuVisibilityChanged,
        is MangaReaderEvent.SettingsSheetVisibilityChanged,
        is MangaReaderEvent.ReadingModeSelected,
        is MangaReaderEvent.OrientationSelected,
        -> {
            reduceChoice(event)
        }
    }

private fun MangaReaderUiState.failed(event: MangaReaderEvent.LoadFailed): MangaReaderUiState =
    copy(
        isLoading = false,
        error = event.error,
        errorDetail = event.detail,
        title = event.title ?: title,
        chapterTitle = event.chapterTitle ?: chapterTitle,
        pages = emptyList(),
        pageImages = emptyMap(),
        pageErrors = emptyMap(),
        hasPreviousChapter = hasPreviousChapter || event.hasPreviousChapter,
        hasNextChapter = hasNextChapter || event.hasNextChapter,
        isAutomationRunning = false,
    )

private fun MangaReaderUiState.showPage(index: Int): MangaReaderUiState {
    if (pages.isEmpty()) return this

    val page = index.coerceIn(minimumValue = 0, maximumValue = pages.lastIndex)
    val shown = copy(currentPage = page, shownTransition = null)

    return if (page != currentPage) shown.withPageChangeFlash() else shown
}

private fun MangaReaderUiState.selectPage(page: Int): MangaReaderUiState =
    if (pages.isEmpty()) {
        this
    } else {
        withMove(item = itemOfPage(page.coerceIn(minimumValue = 0, maximumValue = pages.lastIndex)), isAnimated = false)
    }

private fun MangaReaderUiState.reduceChoice(event: MangaReaderViewerEvent): MangaReaderUiState =
    when (event) {
        is MangaReaderEvent.MenuVisibilityChanged -> {
            copy(isMenuVisible = event.isVisible)
        }

        is MangaReaderEvent.SettingsSheetVisibilityChanged -> {
            copy(isSettingsSheetVisible = event.isVisible)
        }

        is MangaReaderEvent.ReadingModeSelected -> {
            // J2K stops automation whenever it swaps the viewer.
            copy(
                viewerFlags = ReadingMode.withMode(viewerFlags = viewerFlags, mode = event.mode),
                isAutomationRunning = false,
            )
        }

        is MangaReaderEvent.OrientationSelected -> {
            copy(
                viewerFlags =
                    ReaderOrientation
                        .withOrientation(viewerFlags = viewerFlags, orientation = event.orientation),
            )
        }

        is MangaReaderEvent.PageShown,
        is MangaReaderEvent.TransitionShown,
        is MangaReaderEvent.ActionRequested,
        is MangaReaderEvent.PageSelected,
        is MangaReaderEvent.Scrolled,
        -> {
            this
        }
    }

private fun MangaReaderUiState.applyTarget(target: NavigationTarget): MangaReaderUiState =
    when (target) {
        NavigationTarget.ToggleMenu -> {
            copy(isMenuVisible = !isMenuVisible)
        }

        is NavigationTarget.Item -> {
            withMove(item = target.index, isAnimated = settings.isPageTransitionAnimated)
        }

        is NavigationTarget.Scroll -> {
            copy(
                move =
                    ReaderMove.Scroll(
                        id = nextMoveId(),
                        direction = target.direction,
                        isAnimated = settings.isPageTransitionAnimated,
                    ),
            )
        }

        NavigationTarget.None,
        NavigationTarget.NextChapter,
        NavigationTarget.PreviousChapter,
        NavigationTarget.PreviousChapterEnd,
        -> {
            this
        }
    }

private fun MangaReaderUiState.withMove(
    item: Int,
    isAnimated: Boolean,
): MangaReaderUiState = copy(move = ReaderMove.ToItem(id = nextMoveId(), item = item, isAnimated = isAnimated))

private fun MangaReaderUiState.nextMoveId(): Long = (move?.id ?: 0L) + 1L

// The LUT and page action overlays reduce on their own; kept apart so reduce stays one screen long.
private fun MangaReaderUiState.reduceOverlay(event: MangaReaderEvent): MangaReaderUiState =
    if (event is MangaReaderLutEvent) {
        reduceLut(event)
    } else if (event is MangaReaderPageEvent) {
        reducePageAction(event)
    } else {
        this
    }
