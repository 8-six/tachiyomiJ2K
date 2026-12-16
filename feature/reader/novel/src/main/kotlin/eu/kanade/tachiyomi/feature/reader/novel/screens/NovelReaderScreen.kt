package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderViewModel
import eu.kanade.tachiyomi.feature.reader.shared.ReaderChapterBar
import eu.kanade.tachiyomi.feature.reader.shared.ReaderChapterBarState
import eu.kanade.tachiyomi.feature.reader.shared.readerErrorMessage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

const val NOVEL_READER_LIST_TAG = "novel_reader_list"

@Composable
fun NovelReaderScreen(
    viewModel: NovelReaderViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { viewModel.onEvent(NovelReaderEvent.PauseRequested) }
    }

    NovelReaderContent(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelReaderContent(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.chapterTitle.ifEmpty { state.title },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
        bottomBar = {
            ReaderChapterBar(
                state =
                    ReaderChapterBarState(
                        isEnabled = !state.isLoading && state.error == null,
                        hasPreviousChapter = state.hasPreviousChapter,
                        hasNextChapter = state.hasNextChapter,
                    ),
                onPrevious = { onEvent(NovelReaderEvent.PreviousChapterRequested) },
                onNext = { onEvent(NovelReaderEvent.NextChapterRequested) },
            )
        },
    ) { padding ->
        NovelReaderBody(state = state, onEvent = onEvent, contentPadding = padding)
    }
}

@Composable
private fun NovelReaderBody(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    when {
        state.isLoading -> {
            Box(
                modifier = Modifier.padding(contentPadding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        state.error != null -> {
            Box(
                modifier = Modifier.padding(contentPadding).padding(24.dp).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = readerErrorMessage(error = state.error),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        else -> {
            key(state.text) {
                NovelText(state = state, onEvent = onEvent, contentPadding = contentPadding)
            }
        }
    }
}

@Composable
private fun NovelText(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    val scrollState = rememberScrollState()
    val currentOnEvent by rememberUpdatedState(onEvent)
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var isRestored by remember { mutableStateOf(false) }
    var hasReportedViewportFit by remember { mutableStateOf(false) }

    LaunchedEffect(layout) {
        val result = layout

        if (result != null && !isRestored) {
            val offset =
                state.initialOffset.coerceIn(minimumValue = 0L, maximumValue = state.text.length.toLong()).toInt()
            val line = result.getLineForOffset(offset)

            scrollState.scrollTo(result.getLineTop(line).toInt())
            isRestored = true
        }
    }

    LaunchedEffect(scrollState, layout) {
        val result = layout

        if (result != null) {
            snapshotFlow { scrollState.value }
                .distinctUntilChanged()
                .map { y -> result.getLineStart(result.getLineForVerticalPosition(y.toFloat())).toLong() }
                .distinctUntilChanged()
                .collect { offset -> currentOnEvent(NovelReaderEvent.OffsetShown(offset)) }
        }
    }

    LaunchedEffect(scrollState, layout) {
        if (layout != null) {
            snapshotFlow { scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue }
                .distinctUntilChanged()
                .filter { atEnd -> atEnd }
                .collect { currentOnEvent(NovelReaderEvent.EndReached) }
        }
    }

    LaunchedEffect(scrollState, layout, state.text) {
        if (layout != null && state.text.isNotEmpty() && !hasReportedViewportFit) {
            snapshotFlow { scrollState.maxValue == 0 }
                .filter { fits -> fits }
                .first()

            hasReportedViewportFit = true
            currentOnEvent(NovelReaderEvent.ContentFitsViewport)
        }
    }

    Text(
        text = state.text,
        modifier =
            Modifier
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .fillMaxSize()
                .testTag(NOVEL_READER_LIST_TAG)
                .verticalScroll(scrollState),
        style = MaterialTheme.typography.bodyLarge,
        onTextLayout = { result -> layout = result },
    )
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
                    chapterTitle = "Chapter 1",
                    text = "The first paragraph.\n\nThe second paragraph.",
                    hasPreviousChapter = false,
                    hasNextChapter = true,
                ),
            onEvent = {},
        )
    }
}
