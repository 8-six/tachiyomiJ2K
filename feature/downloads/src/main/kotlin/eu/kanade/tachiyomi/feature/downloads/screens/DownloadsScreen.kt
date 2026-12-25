package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiExtendedFab
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.components.DownloadsTopBar
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionsBuilder
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsUiState
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

const val DOWNLOADS_PAUSE_TAG = "downloads_pause"

@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel,
    onBack: () -> Unit,
    onStorageClick: () -> Unit,
    onFolderChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    DownloadsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onStorageClick = onStorageClick,
        onFolderChoose = onFolderChoose,
        modifier = modifier,
    )
}

@Suppress("LongMethod", "LongParameterList") // The queue with its one-shot effects and the ways out of it.
@Composable
fun DownloadsContent(
    state: DownloadsUiState,
    onEvent: (DownloadsEvent) -> Unit,
    onBack: () -> Unit,
    onStorageClick: () -> Unit,
    onFolderChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val failure = stringResource(R.string.downloads_action_failed)
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(state.isActionFailed) {
        if (state.isActionFailed) {
            latestOnEvent(DownloadsEvent.ActionFailureShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(failure)
            }
        }
    }

    TachiScaffold(
        modifier = modifier,
        topBar = {
            DownloadsTopBar(state = state, onEvent = onEvent, onBack = onBack, onStorageClick = onStorageClick)
        },
        snackbarHost = { TachiSnackbarHost(snackbar) },
        floatingActionButton = {
            if (state.hasPending) {
                PauseButton(
                    isPaused = state.isPaused,
                    onClick = { onEvent(DownloadsEvent.PauseToggled) },
                )
            }
        },
    ) { padding ->
        when {
            state.isLoading -> {
                DelayedLoadingState(modifier = Modifier.fillMaxSize().padding(padding))
            }

            state.isLoadFailed -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    ErrorState(
                        title = stringResource(R.string.downloads_load_failed),
                        message = stringResource(R.string.downloads_load_failed_message),
                        retryLabel = stringResource(R.string.downloads_try_again),
                        onRetry = { onEvent(DownloadsEvent.Reloaded) },
                    )
                }
            }

            state.isEmpty -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.downloads_empty_title),
                        message = stringResource(R.string.downloads_empty_message),
                        icon = ImageVector.vectorResource(R.drawable.ic_file_download_24dp),
                    )
                }
            }

            else -> {
                DownloadsList(
                    state = state,
                    onEvent = onEvent,
                    onFolderChoose = onFolderChoose,
                    contentPadding = padding,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun PauseButton(
    isPaused: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(if (isPaused) R.string.downloads_resume else R.string.downloads_pause)
    val icon =
        if (isPaused) Icons.Default.PlayArrow else ImageVector.vectorResource(R.drawable.ic_pause_24dp)

    TachiExtendedFab(
        expanded = true,
        onClick = onClick,
        label = label,
        description = label,
        modifier = Modifier.testTag(DOWNLOADS_PAUSE_TAG),
        icon = { Icon(imageVector = icon, contentDescription = null) },
    )
}

@Preview
@Composable
private fun DownloadsContentPreview() {
    val items =
        listOf(
            DownloadItem(
                key = DownloadItemKey(sourceId = 1L, workPath = "/one-piece", chapterPath = "/1"),
                workTitle = "One Piece",
                sourceName = "MangaDex",
                chapterTitle = "Chapter 1101",
                status = DownloadItemStatus.DOWNLOADING,
                downloadedPages = 7,
                totalPages = 18,
            ),
            DownloadItem(
                key = DownloadItemKey(sourceId = 1L, workPath = "/one-piece", chapterPath = "/2"),
                workTitle = "One Piece",
                sourceName = "MangaDex",
                chapterTitle = "Chapter 1102",
                status = DownloadItemStatus.QUEUED,
            ),
        )

    TachiTheme(dynamicColor = false) {
        DownloadsContent(
            state = DownloadsUiState(isLoading = false, sections = DownloadSectionsBuilder.build(items)),
            onEvent = {},
            onBack = {},
            onStorageClick = {},
            onFolderChoose = {},
        )
    }
}
