package eu.kanade.tachiyomi.feature.reader.manga.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderViewModel
import eu.kanade.tachiyomi.feature.reader.shared.ReaderChapterBar
import eu.kanade.tachiyomi.feature.reader.shared.ReaderChapterBarState
import eu.kanade.tachiyomi.feature.reader.shared.readerErrorMessage
import kotlinx.coroutines.flow.distinctUntilChanged

const val MANGA_READER_PAGER_TAG = "manga_reader_pager"

@Composable
fun MangaReaderScreen(
    viewModel: MangaReaderViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { viewModel.onEvent(MangaReaderEvent.PauseRequested) }
    }

    MangaReaderContent(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaReaderContent(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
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
                onPrevious = { onEvent(MangaReaderEvent.PreviousChapterRequested) },
                onNext = { onEvent(MangaReaderEvent.NextChapterRequested) },
            )
        },
    ) { padding ->
        MangaReaderBody(state = state, onEvent = onEvent, contentPadding = padding)
    }
}

@Composable
private fun MangaReaderBody(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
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
            MangaPages(state = state, onEvent = onEvent, contentPadding = contentPadding)
        }
    }
}

@Composable
private fun MangaPages(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    val pagerState = rememberPagerState(initialPage = state.currentPage, pageCount = { state.pages.size })
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page -> currentOnEvent(MangaReaderEvent.PageShown(page)) }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.targetPage }
            .distinctUntilChanged()
            .collect { page -> currentOnEvent(MangaReaderEvent.PagePrefetchRequested(page)) }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.padding(contentPadding).fillMaxSize().testTag(MANGA_READER_PAGER_TAG),
    ) { page ->
        val bitmap = state.bitmap

        if (page == state.currentPage && bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.manga_reader_page, page + 1, state.pages.size),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }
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
                    bitmap = ImageBitmap(width = 240, height = 360),
                    hasPreviousChapter = true,
                    hasNextChapter = false,
                ),
            onEvent = {},
        )
    }
}
