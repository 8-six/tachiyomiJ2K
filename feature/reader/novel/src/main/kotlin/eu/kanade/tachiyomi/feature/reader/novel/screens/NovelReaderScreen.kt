package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelPagedViewer
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelPositionPill
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelReaderBottomBar
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelReaderTopBar
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelScrollViewer
import eu.kanade.tachiyomi.feature.reader.novel.components.appPaper
import eu.kanade.tachiyomi.feature.reader.novel.components.family
import eu.kanade.tachiyomi.feature.reader.novel.components.importedFontFamily
import eu.kanade.tachiyomi.feature.reader.novel.components.novelPagedLayouts
import eu.kanade.tachiyomi.feature.reader.novel.components.paper
import eu.kanade.tachiyomi.feature.reader.novel.components.tapsAroundPage
import eu.kanade.tachiyomi.feature.reader.novel.components.textStyle
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NovelReaderSettingsSheet
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderViewModel
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelVolumeKey
import eu.kanade.tachiyomi.feature.reader.novel.state.forText
import eu.kanade.tachiyomi.feature.reader.novel.state.importedFont
import eu.kanade.tachiyomi.feature.reader.shared.ReaderBarIconsEffect
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDestination
import eu.kanade.tachiyomi.feature.reader.shared.ReaderErrorContent
import eu.kanade.tachiyomi.feature.reader.shared.ReaderSystemWindowEffects
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBarEdge
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBrightnessEffect
import eu.kanade.tachiyomi.feature.reader.shared.components.readerBarEnter
import eu.kanade.tachiyomi.feature.reader.shared.components.readerBarExit
import eu.kanade.tachiyomi.feature.reader.shared.components.readerFadeIn
import eu.kanade.tachiyomi.feature.reader.shared.readerDim
import android.view.KeyEvent as AndroidKeyEvent
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val NOVEL_READER_ROOT_TAG = "novel_reader_root"

@Composable
fun NovelReaderScreen(
    viewModel: NovelReaderViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: ((chapterPath: String) -> Unit)? = null,
    onLeave: (ReaderDestination) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings = state.settings

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(NovelReaderEvent.Resumed)
        onPauseOrDispose { viewModel.onEvent(NovelReaderEvent.PauseRequested) }
    }

    // The bars come back with the menu, as in the manga reader, and with the search.
    ReaderSystemWindowEffects(
        isKeepScreenOn = settings.isKeepScreenOn,
        isSystemBarsHidden = settings.isFullscreen && !state.isSystemBarShown,
        orientation = settings.orientation,
    )
    ReaderBrightnessEffect(windowBrightness = settings.brightness.window)

    NovelReaderContent(
        state = state,
        // The details and the reader settings are other screens, so those taps leave here.
        onEvent = { event ->
            if (event == NovelReaderEvent.EntryClicked) {
                onLeave(ReaderDestination.ENTRY)
            } else if (event == NovelReaderEvent.ReaderSettingsClicked) {
                onLeave(ReaderDestination.SETTINGS)
            } else {
                viewModel.onEvent(event)
            }
        },
        onBack = onBack,
        modifier = modifier,
        onOpenInWebView =
            onOpenInWebView?.let { open ->
                {
                    viewModel.onEvent(NovelReaderEvent.WebViewOpened)
                    open(viewModel.currentChapterPath)
                }
            },
    )
}

@Composable
fun NovelReaderContent(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: (() -> Unit)? = null,
) {
    val app = appPaper()
    val paper = remember(state.settings, app) { state.settings.paper(app) }
    val style = rememberNovelTextStyle(state = state, paper = paper)

    val focusRequester = remember { FocusRequester() }
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    var searchBarHeight by remember { mutableIntStateOf(0) }

    // Focus can only move to the reader once it is laid out, a frame after it enters the composition.
    LaunchedEffect(focusRequester) {
        withFrameNanos {}
        focusRequester.requestFocus()
    }

    ReaderBarIconsEffect(background = paper.background.takeUnless { state.isSystemBarShown })

    val textState = state.forText()

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(paper.background)
                .testTag(NOVEL_READER_ROOT_TAG)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event -> onReaderKey(event, currentState, currentOnEvent) }
                .focusable(),
    ) {
        CompositionLocalProvider(LocalContentColor provides paper.text) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .readerDim(state.settings.brightness)
                        .stopAutoScrollOnTouch(state.isAutoScrolling, onEvent),
            ) {
                NovelReaderBody(
                    state = textState,
                    style = style,
                    onEvent = onEvent,
                    onOpenInWebView = onOpenInWebView,
                    searchBarHeight = searchBarHeight,
                )
            }
        }

        NovelReaderChrome(state = state, onEvent = onEvent, onBack = onBack, onOpenInWebView = onOpenInWebView)

        if (state.isSettingsSheetVisible) {
            NovelReaderSettingsSheet(settings = state.settings, fonts = state.fonts, onEvent = onEvent)
        }

        if (state.isReady) {
            NovelTextToolsLayer(
                state = textState,
                onEvent = onEvent,
                onSearchBarResize = { height -> searchBarHeight = height },
            )
        }
    }
}

@Composable
private fun BoxScope.NovelReaderChrome(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    onBack: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
) {
    val isVisible = state.isChromeVisible
    val bars = updateTransition(targetState = isVisible, label = "bars")
    val isInTheWay = state.tools.search.isOpen || state.tools.selection != null || state.page?.isPastEnd == true
    // The place stands where the bottom bar does, so it waits for the bar to be gone.
    val isPlaceVisible =
        !bars.currentState && !isVisible && state.settings.isPageNumberShown && state.text.isNotEmpty() && !isInTheWay

    bars.AnimatedVisibility(
        visible = { isShown -> isShown },
        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        enter = readerBarEnter(ReaderBarEdge.TOP),
        exit = readerBarExit(ReaderBarEdge.TOP),
    ) {
        NovelReaderTopBar(state = state, onBack = onBack, onEvent = onEvent, onOpenInWebView = onOpenInWebView)
    }

    bars.AnimatedVisibility(
        visible = { isShown -> isShown },
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        enter = readerBarEnter(ReaderBarEdge.BOTTOM),
        exit = readerBarExit(ReaderBarEdge.BOTTOM),
    ) {
        NovelReaderBottomBar(state = state, onEvent = onEvent)
    }

    AnimatedVisibility(
        visible = isPlaceVisible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
    ) {
        // Under the middle of the text, which stands beside the cutout.
        val (reserved) = viewerInsets(mode = state.settings.readingMode, isFullscreen = state.settings.isFullscreen)
        val sides = reserved.only(WindowInsetsSides.Horizontal)

        NovelPositionPill(
            state = state,
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars.union(sides))
                    .padding(LocalTachiSpacing.current.small),
        )
    }
}

@Composable
private fun rememberNovelTextStyle(
    state: NovelReaderUiState,
    paper: NovelPaper,
): TextStyle {
    val importedPath = state.importedFont?.path
    // One family per file, so the paged layouts keyed by style keep matching while other settings change.
    val importedFamily = remember(importedPath) { importedPath?.let(::importedFontFamily) }
    val family = importedFamily ?: state.settings.font.family()

    return remember(state.settings, paper, family) {
        state.settings.textStyle(color = paper.text, fontFamily = family)
    }
}

// Any key stops auto-scroll, as in J2K. The volume keys turn a screen when Settings > Reader > Novel allows it and
// the menu is closed; their presses and releases are both kept from the system so the volume stays the same.
private fun onReaderKey(
    event: KeyEvent,
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
): Boolean {
    val isDown = event.type == KeyEventType.KeyDown
    val key =
        when (event.nativeKeyEvent.keyCode) {
            AndroidKeyEvent.KEYCODE_VOLUME_UP -> NovelVolumeKey.UP
            AndroidKeyEvent.KEYCODE_VOLUME_DOWN -> NovelVolumeKey.DOWN
            else -> null
        }

    // J2K's Page Up and Page Down always turn a screen, whatever the volume key setting.
    val isForward =
        when (event.nativeKeyEvent.keyCode) {
            AndroidKeyEvent.KEYCODE_PAGE_DOWN -> true
            AndroidKeyEvent.KEYCODE_PAGE_UP -> false
            else -> key?.isForward(settings = state.settings, isMenuVisible = state.isMenuVisible)
        }

    if (state.isAutoScrolling && isDown) onEvent(NovelReaderEvent.AutoScrollStopped)

    if (isForward != null && isDown && event.nativeKeyEvent.repeatCount == 0) {
        onEvent(NovelReaderEvent.PageTurnRequested(isForward = isForward))
    }

    return isForward != null
}

// The first touch anywhere on the text stops auto-scroll and still reaches the text below.
private fun Modifier.stopAutoScrollOnTouch(
    isRunning: Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
): Modifier =
    if (isRunning) {
        pointerInput(onEvent) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onEvent(NovelReaderEvent.AutoScrollStopped)
            }
        }
    } else {
        this
    }

@OptIn(ExperimentalLayoutApi::class) // The insets of hidden system bars.
@Composable
private fun NovelReaderBody(
    state: NovelReaderUiState,
    style: TextStyle,
    onEvent: (NovelReaderEvent) -> Unit,
    onOpenInWebView: (() -> Unit)?,
    searchBarHeight: Int,
) {
    val pagedLayouts = remember { novelPagedLayouts() }
    val error = state.error
    val mode = state.settings.readingMode

    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                DelayedLoadingState(label = stringResource(SharedR.string.reader_loading_chapter))
            }
        }

        error != null -> {
            ReaderErrorContent(
                error = error,
                onRetry = { onEvent(NovelReaderEvent.RetryRequested) },
                modifier = Modifier.readerFadeIn(),
                onOpenInWebView = onOpenInWebView,
                detail = state.errorDetail,
            )
        }

        else -> {
            val (reserved, scrolledUnder) = viewerInsets(mode = mode, isFullscreen = state.settings.isFullscreen)
            val viewerModifier = Modifier.fillMaxSize().windowInsetsPadding(reserved)
            val searchRoom = searchInsets(isOpen = state.tools.search.isOpen, barHeight = searchBarHeight)
            val covered = searchRoom.exclude(reserved)

            val paper = state.settings.paper(appPaper())
            val pillRoom = if (state.settings.isPageNumberShown) positionPillRoom() else 0.dp
            val marginBelow = maxOf(a = state.settings.verticalMargin.dp, b = pillRoom)

            // A new mode starts a fresh viewer, which opens at the jump the mode change asked for.
            key(mode) {
                if (mode == NovelReadingMode.PAGED) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .readerFadeIn()
                                .tapsAroundPage(state.isMenuVisible, onEvent)
                                .then(viewerModifier)
                                .pageMargins(settings = state.settings, below = marginBelow),
                    ) {
                        NovelPagedViewer(
                            state = state,
                            style = style,
                            layouts = pagedLayouts,
                            onEvent = onEvent,
                            cover = covered.overPage(above = state.settings.verticalMargin.dp, below = marginBelow),
                        )
                    }
                } else {
                    NovelScrollViewer(
                        state = state,
                        style = style,
                        onEvent = onEvent,
                        modifier = viewerModifier.drawnAbove(room = pillRoom, paper = paper.background),
                        insets = scrolledUnder.union(covered).asPaddingValues().withRoomBelow(pillRoom),
                    )
                }
            }
        }
    }
}

private fun Modifier.pageMargins(
    settings: NovelReaderSettings,
    below: Dp,
): Modifier =
    padding(
        start = settings.horizontalMargin.dp,
        top = settings.verticalMargin.dp,
        end = settings.horizontalMargin.dp,
        bottom = below,
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun viewerInsets(
    mode: NovelReadingMode,
    isFullscreen: Boolean,
): Pair<WindowInsets, WindowInsets> {
    // The room the viewer reserves and, apart from it, the room the scrolled text runs under. Neither follows the
    // bars' visibility, so showing them does not move the text.
    val bars = WindowInsets.systemBarsIgnoringVisibility
    val cutout = WindowInsets.displayCutout
    val none = WindowInsets()

    return when {
        !isFullscreen -> {
            bars.union(cutout) to none
        }

        mode == NovelReadingMode.PAGED -> {
            bars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).union(cutout) to none
        }

        else -> {
            // The list keeps the cutout's room too, at its ends, so the text scrolls through to the screen's edge.
            val sides = bars.union(cutout)

            sides.only(WindowInsetsSides.Horizontal) to sides.only(WindowInsetsSides.Vertical)
        }
    }
}

@Preview
@Composable
private fun NovelReaderContentPreview() {
    TachiTheme(dynamicColor = false) {
        NovelReaderContent(
            state =
                NovelReaderUiState(
                    isLoading = false,
                    title = "Book",
                    chapters =
                        listOf(
                            NovelChapterText(
                                path = "/c1",
                                title = "Chapter 1",
                                text = "The first paragraph.\n\nThe second paragraph.",
                            ),
                        ),
                    currentChapterPath = "/c1",
                    hasNextChapter = true,
                    isMenuVisible = true,
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
