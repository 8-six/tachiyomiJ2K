package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiExtendedFab
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.domain.browse.local.LocalFolderStatus
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.BrowseBackTopBar
import eu.kanade.tachiyomi.feature.browse.components.LocalFolderItem
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderRow
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersEvent
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersNotice
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersUiState
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

const val LOCAL_FOLDERS_SCREEN_TAG = "local_folders_screen"
const val LOCAL_FOLDERS_ADD_TAG = "local_folders_add"

// Room under the last row for the floating button.
private val ListBottomPadding = 88.dp

/** The tag of a folder's row. */
fun localFolderTag(uri: String): String = "local_folder_$uri"

@Composable
fun LocalFoldersScreen(
    viewModel: LocalFoldersViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent: (LocalFoldersEvent) -> Unit = viewModel::onEvent
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) onEvent(LocalFoldersEvent.FolderPicked(uri.toString()))
        }

    LifecycleResumeEffect(Unit) {
        onEvent(LocalFoldersEvent.Resumed)

        onPauseOrDispose {}
    }

    LocalFoldersContent(
        state = state,
        onEvent = onEvent,
        onAddClick = { context.launchPicker { picker.launch(null) } },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun LocalFoldersContent(
    state: LocalFoldersUiState,
    onEvent: (LocalFoldersEvent) -> Unit,
    onAddClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(state.notice) {
        if (state.notice == LocalFoldersNotice.ADD_FAILED) {
            latestOnEvent(LocalFoldersEvent.NoticeShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(resources.getString(R.string.local_folders_add_failed))
            }
        }
    }

    TachiScaffold(
        modifier = modifier.testTag(LOCAL_FOLDERS_SCREEN_TAG),
        topBar = { BrowseBackTopBar(title = stringResource(R.string.browse_local_folders), onBack = onBack) },
        floatingActionButton = {
            val label = stringResource(R.string.local_folders_add)

            TachiExtendedFab(
                expanded = true,
                onClick = onAddClick,
                label = label,
                description = label,
                modifier = Modifier.testTag(LOCAL_FOLDERS_ADD_TAG),
                icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
            )
        },
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isLoading -> {
                DelayedLoadingState(modifier = Modifier.padding(padding).fillMaxSize())
            }

            state.folders.isEmpty() -> {
                EmptyState(
                    title = stringResource(R.string.local_folders_empty),
                    message = stringResource(R.string.local_folders_empty_message),
                    modifier = Modifier.padding(padding).fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(bottom = ListBottomPadding),
                ) {
                    itemsIndexed(items = state.folders, key = { _, row -> row.uri }) { index, row ->
                        LocalFolderItem(
                            row = row,
                            onRemove = { onEvent(LocalFoldersEvent.FolderRemoved(row.uri)) },
                            modifier =
                                tachiRowMotion()
                                    .tachiCardRow(isFirst = index == 0, isLast = index == state.folders.lastIndex)
                                    .testTag(localFolderTag(row.uri)),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun LocalFoldersContentPreview() {
    TachiTheme(dynamicColor = false) {
        LocalFoldersContent(
            state =
                LocalFoldersUiState(
                    isLoading = false,
                    folders =
                        listOf(
                            LocalFolderRow(
                                uri = "content://com.android.externalstorage.documents/tree/primary%3AManga",
                                label = SafTreeLabel(volumeId = "primary", path = "Manga"),
                                status = LocalFolderStatus.OK,
                            ),
                            LocalFolderRow(
                                uri = "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3ABooks",
                                label = SafTreeLabel(volumeId = "1A2B-3C4D", path = "Books"),
                                status = LocalFolderStatus.ACCESS_LOST,
                            ),
                        ),
                ),
            onEvent = {},
            onAddClick = {},
            onBack = {},
        )
    }
}
