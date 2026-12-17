package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelPagedViewer
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelReaderBottomBar
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelReaderTopBar
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelScrollViewer
import eu.kanade.tachiyomi.feature.reader.novel.components.paper
import eu.kanade.tachiyomi.feature.reader.novel.components.textStyle
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NovelReaderSettingsSheet
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderViewModel
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.readerErrorMessage

const val NOVEL_READER_ROOT_TAG = "novel_reader_root"

@Composable
fun NovelReaderScreen(
    viewModel: NovelReaderViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    val isKeepScreenOn = state.settings.isKeepScreenOn

    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { viewModel.onEvent(NovelReaderEvent.PauseRequested) }
    }

    DisposableEffect(view, isKeepScreenOn) {
        view.keepScreenOn = isKeepScreenOn

        onDispose { view.keepScreenOn = false }
    }

    NovelReaderContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun NovelReaderContent(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = remember(state.settings) { state.settings.paper() }
    val style = remember(state.settings, paper) { state.settings.textStyle(color = paper.text) }
    val isChromeVisible = state.isMenuVisible || state.error != null

    Box(modifier = modifier.fillMaxSize().background(paper.background).testTag(NOVEL_READER_ROOT_TAG)) {
        CompositionLocalProvider(LocalContentColor provides paper.text) {
            NovelReaderBody(state = state, style = style, onEvent = onEvent)
        }

        AnimatedVisibility(
            visible = isChromeVisible,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            enter = slideInVertically { height -> -height } + fadeIn(),
            exit = slideOutVertically { height -> -height } + fadeOut(),
        ) {
            NovelReaderTopBar(state = state, onBack = onBack, onEvent = onEvent)
        }

        AnimatedVisibility(
            visible = isChromeVisible,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            enter = slideInVertically { height -> height } + fadeIn(),
            exit = slideOutVertically { height -> height } + fadeOut(),
        ) {
            NovelReaderBottomBar(state = state, onEvent = onEvent)
        }

        if (state.isSettingsSheetVisible) NovelReaderSettingsSheet(settings = state.settings, onEvent = onEvent)

        if (state.isReady) NovelTextToolsLayer(state = state, onEvent = onEvent)
    }
}

@Composable
private fun NovelReaderBody(
    state: NovelReaderUiState,
    style: TextStyle,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val error = state.error
    val mode = state.settings.readingMode

    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        error != null -> {
            Box(modifier = Modifier.fillMaxSize().padding(spacing.large), contentAlignment = Alignment.Center) {
                Text(
                    text = readerErrorMessage(error = error),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }

        else -> {
            val viewerModifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)

            // A new mode starts a fresh viewer, which opens at the jump the mode change asked for.
            key(mode) {
                if (mode == NovelReadingMode.PAGED) {
                    NovelPagedViewer(
                        state = state,
                        style = style,
                        onEvent = onEvent,
                        modifier =
                            viewerModifier.padding(
                                horizontal = state.settings.horizontalMargin.dp,
                                vertical = state.settings.verticalMargin.dp,
                            ),
                    )
                } else {
                    NovelScrollViewer(state = state, style = style, onEvent = onEvent, modifier = viewerModifier)
                }
            }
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
