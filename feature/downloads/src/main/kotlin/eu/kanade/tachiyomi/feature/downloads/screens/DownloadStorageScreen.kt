package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.components.StorageFolderCard
import eu.kanade.tachiyomi.feature.downloads.components.StorageFolderRow
import eu.kanade.tachiyomi.feature.downloads.components.storageSize
import eu.kanade.tachiyomi.feature.downloads.overlays.StorageDeleteDialog
import eu.kanade.tachiyomi.feature.downloads.state.DownloadFolderSize
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageNotice
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageUiState
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageViewModel
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsFolder
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

const val STORAGE_DELETE_TAG = "storage_delete_selected"
const val STORAGE_LIST_TAG = "storage_list"

private val ListTop = 4.dp
private val ListBottom = 16.dp
private val FoldersTop = 16.dp

/** With [isChoosing], the folder picker opens over the screen, which then offers the restart the new folder needs. */
@Composable
fun DownloadStorageScreen(
    viewModel: DownloadStorageViewModel,
    onBack: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    isChoosing: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            viewModel.onEvent(DownloadStorageEvent.FolderPicked(uri?.toString()))
        }

    var isPickerDue by rememberSaveable { mutableStateOf(isChoosing) }

    SideEffect {
        if (isPickerDue) {
            isPickerDue = false
            context.launchPicker { picker.launch(null) }
        }
    }

    DownloadStorageContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onChangeFolder = { context.launchPicker { picker.launch(null) } },
        onRestart = onRestart,
        modifier = modifier,
    )
}

@Suppress("LongParameterList") // The state, its events and the ways out of the screen.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadStorageContent(
    state: DownloadStorageUiState,
    onEvent: (DownloadStorageEvent) -> Unit,
    onBack: () -> Unit,
    onChangeFolder: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }

    StorageNoticeEffect(notice = state.notice, snackbar = snackbar, onEvent = onEvent)

    TachiScaffold(
        modifier = modifier,
        topBar = {
            TachiTopBar(
                title = stringResource(R.string.storage_title),
                navigationIcon = {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(UiR.string.ui_back),
                        onClick = onBack,
                    )
                },
                actions = {
                    TachiIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(UiR.string.ui_refresh),
                        onClick = { onEvent(DownloadStorageEvent.Refreshed) },
                        enabled = !state.isLoading && !state.isDeleting,
                    )
                },
            )
        },
        snackbarHost = { TachiSnackbarHost(snackbar) },
        bottomBar = {
            if (state.selected.isNotEmpty()) {
                TachiFilledButton(
                    onClick = { onEvent(DownloadStorageEvent.DeleteClicked) },
                    enabled = !state.isDeleting,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = scaled(8.dp))
                            .testTag(STORAGE_DELETE_TAG),
                ) {
                    Text(text = stringResource(R.string.storage_delete_selected, storageSize(state.selectedBytes)))
                }
            }
        },
    ) { padding ->
        StorageBody(
            state = state,
            onEvent = onEvent,
            onChangeFolder = onChangeFolder,
            onRestart = onRestart,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }

    if (state.isConfirmingDelete) {
        StorageDeleteDialog(
            count = state.selected.size,
            sizeText = storageSize(state.selectedBytes),
            onConfirm = { onEvent(DownloadStorageEvent.DeleteConfirmed) },
            onDismiss = { onEvent(DownloadStorageEvent.DeleteDismissed) },
        )
    }
}

@Composable
private fun StorageBody(
    state: DownloadStorageUiState,
    onEvent: (DownloadStorageEvent) -> Unit,
    onChangeFolder: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalText =
        if (state.isLoading) {
            stringResource(R.string.storage_loading)
        } else if (state.isFolderMissing) {
            null
        } else {
            stringResource(R.string.storage_total, storageSize(state.totalBytes))
        }

    val isEmpty =
        !state.isLoading &&
            !state.isDeleting &&
            !state.isFolderMissing &&
            state.folders.isEmpty()

    if (isEmpty) {
        EmptyStorageBody(
            state = state,
            totalText = totalText,
            onChangeFolder = onChangeFolder,
            onRestart = onRestart,
            modifier = modifier,
        )
    } else {
        LazyColumn(
            modifier = modifier.testTag(STORAGE_LIST_TAG),
            contentPadding = PaddingValues(top = scaled(ListTop), bottom = scaled(ListBottom)),
        ) {
            item(key = "folder") {
                StorageFolderCard(
                    folder = state.folder,
                    totalText = totalText,
                    isMissing = state.isFolderMissing,
                    onChangeFolder = onChangeFolder,
                    onRestart = onRestart,
                )
            }

            when {
                state.isLoading || state.isDeleting -> {
                    item(key = "loading") { DelayedLoadingState(label = stringResource(R.string.storage_loading)) }
                }

                state.isFolderMissing -> {}

                else -> {
                    item(key = "gap") { Spacer(modifier = Modifier.height(FoldersTop)) }

                    itemsIndexed(items = state.folders, key = { _, folder -> folder.id }) { index, folder ->
                        StorageFolderRow(
                            folder = folder,
                            isSelected = folder.id in state.selected,
                            onToggle = { onEvent(DownloadStorageEvent.FolderToggled(folder.id)) },
                            modifier =
                                Modifier.tachiCardRow(isFirst = index == 0, isLast = index == state.folders.lastIndex),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStorageBody(
    state: DownloadStorageUiState,
    totalText: String?,
    onChangeFolder: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .padding(top = scaled(ListTop), bottom = scaled(ListBottom)),
    ) {
        StorageFolderCard(
            folder = state.folder,
            totalText = totalText,
            isMissing = state.isFolderMissing,
            onChangeFolder = onChangeFolder,
            onRestart = onRestart,
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val viewportHeight = maxHeight

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag(STORAGE_LIST_TAG)
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewportHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                EmptyState(
                    title = stringResource(R.string.storage_empty),
                    message = stringResource(R.string.storage_empty_message),
                )
            }
        }
    }
}

@Composable
private fun StorageNoticeEffect(
    notice: DownloadStorageNotice?,
    snackbar: SnackbarHostState,
    onEvent: (DownloadStorageEvent) -> Unit,
) {
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(notice) {
        if (notice != null) {
            latestOnEvent(DownloadStorageEvent.NoticeShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(resources.getString(notice.message()))
            }
        }
    }
}

private fun DownloadStorageNotice.message(): Int =
    when (this) {
        DownloadStorageNotice.DELETED -> R.string.storage_deleted
        DownloadStorageNotice.DELETE_FAILED -> R.string.storage_delete_failed
        DownloadStorageNotice.FOLDER_REFUSED -> R.string.storage_folder_refused
        DownloadStorageNotice.LOAD_FAILED -> R.string.storage_load_failed
    }

@Preview
@Composable
private fun DownloadStorageContentPreview() {
    TachiTheme(dynamicColor = false) {
        DownloadStorageContent(
            state =
                DownloadStorageUiState(
                    isLoading = false,
                    folder = DownloadsFolder(path = "Download/Tachiyomi"),
                    folders =
                        listOf(
                            DownloadFolderSize(
                                id = "MangaDex/One Piece",
                                sourceName = "MangaDex",
                                workName = "One Piece",
                                bytes = 734_003_200L,
                            ),
                        ),
                ),
            onEvent = {},
            onBack = {},
            onChangeFolder = {},
            onRestart = {},
        )
    }
}
