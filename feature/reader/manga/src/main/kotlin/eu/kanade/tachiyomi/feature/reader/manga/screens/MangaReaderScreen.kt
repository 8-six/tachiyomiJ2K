package eu.kanade.tachiyomi.feature.reader.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.feature.reader.manga.components.MangaPagedViewer
import eu.kanade.tachiyomi.feature.reader.manga.components.MangaReaderBottomBar
import eu.kanade.tachiyomi.feature.reader.manga.components.MangaReaderTopBar
import eu.kanade.tachiyomi.feature.reader.manga.components.MangaWebtoonViewer
import eu.kanade.tachiyomi.feature.reader.manga.components.PageActionsHost
import eu.kanade.tachiyomi.feature.reader.manga.components.PageNumberLabel
import eu.kanade.tachiyomi.feature.reader.manga.components.ReaderBrightnessEffect
import eu.kanade.tachiyomi.feature.reader.manga.components.ReaderFlashOverlay
import eu.kanade.tachiyomi.feature.reader.manga.components.ReaderHdrEffect
import eu.kanade.tachiyomi.feature.reader.manga.components.ReaderTapZones
import eu.kanade.tachiyomi.feature.reader.manga.components.ReaderWindowEffects
import eu.kanade.tachiyomi.feature.reader.manga.components.VERTICAL_BAR_MIN_SPACE
import eu.kanade.tachiyomi.feature.reader.manga.components.VerticalPageBar
import eu.kanade.tachiyomi.feature.reader.manga.components.dismissTapZonesOnTouch
import eu.kanade.tachiyomi.feature.reader.manga.components.isConfirmKey
import eu.kanade.tachiyomi.feature.reader.manga.components.isPageShaderSupported
import eu.kanade.tachiyomi.feature.reader.manga.components.pageRenderEffect
import eu.kanade.tachiyomi.feature.reader.manga.components.readerColorOverlay
import eu.kanade.tachiyomi.feature.reader.manga.components.readerKeyOf
import eu.kanade.tachiyomi.feature.reader.manga.components.rememberPageRenderEffect
import eu.kanade.tachiyomi.feature.reader.manga.components.stopAutomationOnTouch
import eu.kanade.tachiyomi.feature.reader.manga.components.verticalBarHeight
import eu.kanade.tachiyomi.feature.reader.manga.overlays.ChapterListSlot
import eu.kanade.tachiyomi.feature.reader.manga.overlays.ReaderSettingsSheet
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderViewModel
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBottomButton
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.StripZoomState
import eu.kanade.tachiyomi.feature.reader.manga.state.cutoutFor
import eu.kanade.tachiyomi.feature.reader.manga.state.forPages
import eu.kanade.tachiyomi.feature.reader.manga.state.keyResult
import eu.kanade.tachiyomi.feature.reader.manga.state.pageEffects
import eu.kanade.tachiyomi.feature.reader.manga.state.windowBrightness
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.ReaderErrorContent

const val MANGA_READER_ROOT_TAG = "manga_reader_root"

@Composable
fun MangaReaderScreen(
    viewModel: MangaReaderViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: ((chapterPath: String) -> Unit)? = null,
    onOpenEntry: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings = state.settings

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(MangaReaderEvent.Resumed)
        onPauseOrDispose { viewModel.onEvent(MangaReaderEvent.PauseRequested) }
    }

    val windowSize = LocalWindowInfo.current.containerSize
    val isLandscape = windowSize.width > windowSize.height

    ReaderWindowEffects(
        isKeepScreenOn = settings.isKeepScreenOn,
        isSystemBarsHidden = settings.isFullscreen && !state.isMenuVisible,
        cutoutBehavior = settings.cutoutFor(isLandscape = isLandscape),
        orientation = state.orientation,
    )
    ReaderBrightnessEffect(windowBrightness = settings.windowBrightness())
    ReaderHdrEffect(isHdr = settings.isHdr)

    MangaReaderContent(
        state = state,
        // The details are another screen, so that tap leaves here.
        onEvent = { event ->
            if (event == MangaReaderEvent.EntryClicked) onOpenEntry() else viewModel.onEvent(event)
        },
        onBack = onBack,
        modifier = modifier,
        onOpenInWebView =
            onOpenInWebView?.let { open ->
                {
                    viewModel.onEvent(MangaReaderEvent.WebViewOpened)
                    open(viewModel.currentChapterPath)
                }
            },
    )
}

@Suppress("LongMethod", "LabeledExpression") // The reader root holds the key handling and every overlay.
@Composable
fun MangaReaderContent(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: (() -> Unit)? = null,
) {
    val focusRequester = remember { FocusRequester() }
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val bottomBar = remember { ReaderBarSize() }

    // Focus can only move to the reader once it is laid out, a frame after it enters the composition.
    LaunchedEffect(focusRequester) {
        withFrameNanos {}
        focusRequester.requestFocus()
    }

    val onKeyEvent: (KeyEvent) -> Boolean = onKey@{ event ->
        // J2K keeps the confirm keys from pressing the hidden menu's buttons.
        if (!currentState.isMenuVisible && isConfirmKey(event.nativeKeyEvent.keyCode)) return@onKey true

        val key = readerKeyOf(event.nativeKeyEvent.keyCode)
        val result =
            key?.let { pressed ->
                currentState.keyResult(
                    key = pressed,
                    isDown = event.type == KeyEventType.KeyDown,
                    isRepeat = event.nativeKeyEvent.repeatCount > 0,
                )
            }

        // J2K stops hands-free reading on any key press, then handles the key as usual.
        if (currentState.isAutomationRunning && event.type == KeyEventType.KeyDown) {
            currentOnEvent(MangaReaderEvent.AutomationStopped)
        }

        result?.action?.let { action -> currentOnEvent(MangaReaderEvent.ActionRequested(action)) }
        result?.isHandled == true
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                // J2K's webtoon strips always sit on black, whatever the reader background.
                .background(if (state.readingMode.isPaged) state.settings.background.color() else Color.Black)
                .testTag(MANGA_READER_ROOT_TAG)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent(onKeyEvent)
                .focusable(),
    ) {
        ReaderPages(state = state.forPages(), onEvent = onEvent, onOpenInWebView = onOpenInWebView)

        ReaderFlashOverlay(flash = state.flash)

        ReaderTapZones(state = state)

        ReaderChrome(
            state = state,
            onEvent = onEvent,
            onBack = onBack,
            onOpenInWebView = onOpenInWebView,
            bottomBar = bottomBar,
        )

        ChapterListSlot(state = state, onEvent = onEvent)

        if (state.isSettingsSheetVisible) {
            ReaderSettingsSheet(
                viewerFlags = state.viewerFlags,
                settings = state.settings,
                lutProblem = state.lutProblem,
                onEvent = onEvent,
            )
        }

        ReaderNotices(state = state, bars = bottomBar, onEvent = onEvent)
    }
}

// The pages under the colour overlay and the page effects. The effects are remembered by the settings, so the shader
// effect and the page filter are only rebuilt when they change.
@Composable
private fun ReaderPages(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    onOpenInWebView: (() -> Unit)?,
) {
    val pageEffects = remember(state.settings, state.lut) { state.pageEffects(isGpuSupported = isPageShaderSupported) }
    val renderEffect = rememberPageRenderEffect(pageEffects)
    val pageColorFilter =
        remember(pageEffects, renderEffect) {
            pageEffects.colorMatrix?.takeIf { renderEffect == null }?.let(ColorFilter::colorMatrix)
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .readerColorOverlay(state.settings)
                .pageRenderEffect(renderEffect)
                .stopAutomationOnTouch(isRunning = state.isAutomationRunning, onEvent = onEvent)
                .dismissTapZonesOnTouch(isShown = state.isTapZonesShown, onEvent = onEvent),
    ) {
        CompositionLocalProvider(LocalContentColor provides state.settings.background.contentColor()) {
            MangaReaderBody(
                state = state,
                pageColorFilter = pageColorFilter,
                onEvent = onEvent,
                onOpenInWebView = onOpenInWebView,
            )
        }
    }
}

@Composable
private fun BoxScope.ReaderChrome(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    onBack: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    bottomBar: ReaderBarSize,
) {
    val isVisible = state.isChromeVisible
    val isPageNumberVisible =
        !isVisible && state.settings.isPageNumberShown && state.pages.isNotEmpty() && state.shownTransition == null
    val density = LocalDensity.current
    var topBarHeight by remember { mutableIntStateOf(0) }
    // The space J2K gives the vertical bar: between the toolbar and the bottom bar, less a small gap.
    val barSpace =
        with(density) { (LocalWindowInfo.current.containerSize.height - topBarHeight - bottomBar.height).toDp() } -
            LocalTachiSpacing.current.medium
    val isVerticalBar = state.isVerticalSeekbar && barSpace > VERTICAL_BAR_MIN_SPACE

    AnimatedVisibility(
        visible = isVisible,
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { size -> topBarHeight = size.height },
        enter = slideInVertically { height -> -height } + fadeIn(),
        exit = slideOutVertically { height -> -height } + fadeOut(),
    ) {
        MangaReaderTopBar(state = state, onEvent = onEvent, onBack = onBack)
    }

    AnimatedVisibility(
        visible = isVisible,
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { size -> bottomBar.height = size.height },
        enter = slideInVertically { height -> height } + fadeIn(),
        exit = slideOutVertically { height -> height } + fadeOut(),
    ) {
        MangaReaderBottomBar(
            state = state,
            onEvent = onEvent,
            isPageSeekShown = !isVerticalBar,
            onOpenInWebView = onOpenInWebView,
        )
    }

    SideEffect { bottomBar.isSideShown = isVisible && isVerticalBar }

    VerticalBarSlot(
        state = state,
        isVisible = isVisible && isVerticalBar,
        bars = bottomBar,
        space = barSpace,
        onEvent = onEvent,
    )

    if (isPageNumberVisible) {
        PageNumberLabel(
            state = state,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(LocalTachiSpacing.current.small),
        )
    }
}

private val MangaReaderUiState.isChromeVisible: Boolean
    get() = isMenuVisible || error != null

// The page actions and their notices, which stay clear of the bars. The bottom one already covers the navigation bar.
@Composable
private fun BoxScope.ReaderNotices(
    state: MangaReaderUiState,
    bars: ReaderBarSize,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val density = LocalDensity.current
    val barPadding = with(density) { if (state.isChromeVisible) bars.height.toDp() else 0.dp }
    val sidePadding = with(density) { if (bars.isSideShown) bars.sideWidth.toDp() else 0.dp }
    val isSideLeft = state.settings.isVerticalSeekbarDockedLeft

    PageActionsHost(
        state = state.pageActions,
        onEvent = onEvent,
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .consumeWindowInsets(PaddingValues(bottom = barPadding))
                .padding(
                    start = if (isSideLeft) sidePadding else 0.dp,
                    end = if (isSideLeft) 0.dp else sidePadding,
                    bottom = barPadding,
                ),
        seriesMode =
            ReadingMode.fromFlag(state.viewerFlags)?.takeIf { mode ->
                !state.isLoading && mode.flagValue != state.settings.defaultReadingMode
            },
    )
}

// J2K's vertical seekbar, on the side the settings pick, just above the bottom bar.
@Composable
private fun BoxScope.VerticalBarSlot(
    state: MangaReaderUiState,
    isVisible: Boolean,
    bars: ReaderBarSize,
    space: Dp,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    AnimatedVisibility(
        visible = isVisible,
        modifier =
            Modifier
                .align(if (state.settings.isVerticalSeekbarDockedLeft) Alignment.BottomStart else Alignment.BottomEnd)
                .padding(bottom = with(LocalDensity.current) { bars.height.toDp() } + spacing.small)
                .onSizeChanged { size -> bars.sideWidth = size.width }
                .padding(horizontal = spacing.small)
                .height(verticalBarHeight(space = space, percent = state.settings.verticalSeekbarHeightPercent)),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        VerticalPageBar(state = state, onEvent = onEvent)
    }
}

@Composable
private fun MangaReaderBody(
    state: MangaReaderUiState,
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
    onOpenInWebView: (() -> Unit)?,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val error = state.error
    val windowSize = LocalWindowInfo.current.containerSize
    val isLandscape = windowSize.width > windowSize.height
    val isCutoutPadded = state.settings.cutoutFor(isLandscape = isLandscape) == CutoutBehavior.PAD

    // J2K's strip keeps its zoom into the next chapter; another reading mode starts unzoomed.
    val stripZoom = remember(state.readingMode) { StripZoomState() }

    DisposableEffect(isLandscape) {
        currentOnEvent(MangaReaderEvent.LandscapeChanged(isLandscape))
        onDispose {}
    }

    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TachiLoadingIndicator()
            }
        }

        error != null -> {
            MangaReaderError(
                error = error,
                onRetry = { currentOnEvent(MangaReaderEvent.RetryRequested) },
                onOpenInWebView = onOpenInWebView,
            )
        }

        else -> {
            val cutoutPadding =
                if (isCutoutPadded) {
                    Modifier.windowInsetsPadding(WindowInsets.displayCutout)
                } else {
                    Modifier
                }

            val taps =
                Modifier.pointerInput(Unit) {
                    detectTapGestures { offset ->
                        currentOnEvent(MangaReaderEvent.Tapped(x = offset.x / size.width, y = offset.y / size.height))
                    }
                }

            val viewerModifier = Modifier.fillMaxSize().then(cutoutPadding).then(taps)

            // A new chapter or reading mode starts a fresh viewer at the current position.
            key(state.chapterTitle, state.pages, state.readingMode) {
                if (state.readingMode.isPaged) {
                    MangaPagedViewer(
                        state = state,
                        pageColorFilter = pageColorFilter,
                        onEvent = onEvent,
                        modifier = viewerModifier,
                    )
                } else {
                    MangaWebtoonViewer(
                        state = state,
                        zoom = stripZoom,
                        pageColorFilter = pageColorFilter,
                        onEvent = onEvent,
                        modifier = viewerModifier,
                    )
                }
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun ReaderBackground.color(): Color =
    when (this) {
        ReaderBackground.WHITE -> Color.White
        ReaderBackground.BLACK -> Color.Black
        ReaderBackground.GRAY -> Color.DarkGray
        ReaderBackground.THEME, ReaderBackground.SMART_THEME -> MaterialTheme.colorScheme.background
        ReaderBackground.SMART_PAGE -> Color.White
    }

@Composable
@ReadOnlyComposable
private fun ReaderBackground.contentColor(): Color =
    when (this) {
        ReaderBackground.WHITE -> Color.Black
        ReaderBackground.BLACK, ReaderBackground.GRAY -> Color.White
        ReaderBackground.THEME, ReaderBackground.SMART_THEME -> MaterialTheme.colorScheme.onBackground
        ReaderBackground.SMART_PAGE -> Color.Black
    }

@Preview
@Composable
private fun MangaReaderContentPreview() {
    TachiTheme(dynamicColor = false) {
        MangaReaderContent(
            state =
                MangaReaderUiState(
                    isLoading = false,
                    title = "Blue Period",
                    chapterTitle = "Chapter 3",
                    pages = listOf("1", "2"),
                    pageImages = mapOf(0 to ImageBitmap(width = 240, height = 360)),
                    hasPreviousChapter = true,
                    isMenuVisible = true,
                    settings =
                        MangaReaderSettings(
                            bottomButtons = listOf(ReaderBottomButton.READING_MODE, ReaderBottomButton.ROTATION),
                        ),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}

// The message sits past the cutout, the system bars and the rail. The reader hides the bars as it opens, so their
// room is kept whether they show or not, and the message stays where it first showed.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MangaReaderError(
    error: ReaderError,
    onRetry: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
) {
    val kept = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ReaderErrorContent(
            error = error,
            onRetry = onRetry,
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(kept)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 72.dp, vertical = 24.dp),
            onOpenInWebView = onOpenInWebView,
        )
    }
}
