package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val NEW_CATEGORY = -1L

/** J2K's Edit categories for the library tab of [kind]. */
@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    kind: MediaKind,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Opens with this category's dialog, and leaves when it closes, as J2K's dialog over the library does. */
    editId: Long? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SideEffect(kind) { viewModel.onEvent(CategoriesEvent.Opened(kind)) }

    CategoriesContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier,
        editId = editId,
    )
}

@Composable
internal fun CategoriesContent(
    state: CategoriesUiState,
    onEvent: (CategoriesEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    editId: Long? = null,
) {
    val host = remember { SnackbarHostState() }
    var editingId by rememberSaveable { mutableStateOf(editId) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isSortDialogShown by rememberSaveable { mutableStateOf(false) }

    state.notice?.let { notice -> CategoriesNoticeEffect(notice = notice, host = host, onEvent = onEvent) }

    TachiScaffold(
        modifier = modifier,
        topBar = { CategoriesTopBar(state.kind, onBack) { isSortDialogShown = true } },
        snackbarHost = { TachiSnackbarHost(hostState = host) },
    ) { padding ->
        if (state.isLoading) {
            DelayedLoadingState(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            CategoriesList(
                categories = state.categories,
                onAction = { action ->
                    when (action) {
                        CategoryAction.Create -> editingId = NEW_CATEGORY
                        is CategoryAction.Edit -> editingId = action.id
                        is CategoryAction.Delete -> deletingId = action.id
                        is CategoryAction.Reorder -> onEvent(CategoriesEvent.Reordered(action.ids))
                    }
                },
                contentPadding = padding,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    // Until its row has loaded, a category asked for has no dialog, which would read as a new one.
    editingId?.takeIf { id -> id == NEW_CATEGORY || state.categories.items.any { row -> row.id == id } }?.let { id ->
        CategoryEditHost(
            state = state,
            id = id,
            onEvent = onEvent,
            onClose = {
                editingId = null

                if (id == editId) onBack()
            },
        )
    }

    deletingId?.let { id ->
        CategoryDeleteDialog(
            onConfirm = {
                deletingId = null
                onEvent(CategoriesEvent.Deleted(id))
            },
            onDismiss = { deletingId = null },
        )
    }

    if (isSortDialogShown) {
        CategorySortDialog(
            onSort = { mode ->
                isSortDialogShown = false
                onEvent(CategoriesEvent.SortRequested(mode))
            },
            onDismiss = { isSortDialogShown = false },
        )
    }
}

@Composable
private fun CategoryEditHost(
    state: CategoriesUiState,
    id: Long,
    onEvent: (CategoriesEvent) -> Unit,
    onClose: () -> Unit,
) {
    val editing = state.categories.items.firstOrNull { row -> row.id == id }

    CategoryEditDialog(
        editing = editing,
        categories = state.categories,
        flags = state.rules.flagsFor(editing?.id),
        onConfirm = { name, flags, details ->
            onClose()
            onEvent(
                if (editing == null) {
                    CategoriesEvent.Created(name = name, flags = flags, details = details)
                } else {
                    CategoriesEvent.Edited(id = id, name = name, flags = flags, details = details)
                },
            )
        },
        onDismiss = onClose,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoriesTopBar(
    kind: MediaKind,
    onBack: () -> Unit,
    onSortClick: () -> Unit,
) {
    TachiTopBar(
        // J2K names the novel library's categories apart.
        title = {
            val title =
                if (kind == MediaKind.NOVEL) {
                    R.string.library_edit_novel_categories
                } else {
                    R.string.library_edit_categories
                }

            Text(text = stringResource(title))
        },
        navigationIcon = {
            TachiTooltip(label = stringResource(UiR.string.ui_back)) {
                TachiIconButton(onClick = onBack, modifier = Modifier.size(TachiTokens.TouchTarget)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(UiR.string.ui_back),
                    )
                }
            }
        },
        actions = {
            TachiTooltip(label = stringResource(R.string.library_sort_categories)) {
                TachiIconButton(onClick = onSortClick, modifier = Modifier.size(TachiTokens.TouchTarget)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sort_24dp),
                        contentDescription = stringResource(R.string.library_sort_categories),
                    )
                }
            }
        },
    )
}

@Composable
private fun CategoriesNoticeEffect(
    notice: CategoriesNotice,
    host: SnackbarHostState,
    onEvent: (CategoriesEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(notice.id) {
        val result =
            when (notice) {
                is CategoriesNotice.Deleted -> {
                    host.showSnackbar(
                        message = resources.getString(R.string.library_category_deleted),
                        actionLabel = resources.getString(UiR.string.ui_undo),
                        duration = SnackbarDuration.Long,
                    )
                }

                is CategoriesNotice.NameTaken -> {
                    host.showSnackbar(message = resources.getString(R.string.library_category_exists))
                }

                is CategoriesNotice.Sorted -> {
                    host.showSnackbar(message = resources.getString(R.string.library_categories_sorted))
                }
            }

        val event =
            when (notice) {
                is CategoriesNotice.Deleted -> {
                    if (result == SnackbarResult.ActionPerformed) {
                        CategoriesEvent.DeleteUndone(notice.id)
                    } else {
                        CategoriesEvent.NoticeDismissed(notice.id)
                    }
                }

                is CategoriesNotice.NameTaken, is CategoriesNotice.Sorted -> {
                    CategoriesEvent.NoticeDismissed(notice.id)
                }
            }

        currentOnEvent(event)
    }
}
