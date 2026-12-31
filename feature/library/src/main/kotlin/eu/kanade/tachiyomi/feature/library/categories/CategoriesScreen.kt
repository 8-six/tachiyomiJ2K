package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val NEW_CATEGORY = -1L

/** J2K's Edit categories. */
@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Opens with this category's dialog, and leaves when it closes, as J2K's dialog over the library does. */
    editId: Long? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SideEffect(Unit) { viewModel.onEvent(CategoriesEvent.Opened) }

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
        topBar = {
            CategoriesTopBar(
                onBack = onBack,
                onSortClick = { isSortDialogShown = true },
                onAddClick = { editingId = NEW_CATEGORY },
            )
        },
        snackbarHost = { TachiSnackbarHost(hostState = host) },
    ) { padding ->
        CategoriesBody(
            state = state,
            contentPadding = padding,
            onAction = { action ->
                when (action) {
                    is CategoryAction.Edit -> editingId = action.id
                    is CategoryAction.Delete -> deletingId = action.id
                    is CategoryAction.Reorder -> onEvent(CategoriesEvent.Reordered(action.ids))
                }
            },
        )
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
        flags = state.rules.flagsFor(editing?.ids.orEmpty()),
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
    onBack: () -> Unit,
    onSortClick: () -> Unit,
    onAddClick: () -> Unit,
) {
    TachiTopBar(
        title = { Text(text = stringResource(R.string.library_categories)) },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        actions = {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_sort_24dp),
                contentDescription = stringResource(R.string.library_sort_categories),
                onClick = onSortClick,
            )
            TachiIconButton(
                icon = Icons.Default.Add,
                contentDescription = stringResource(UiR.string.ui_new_category),
                onClick = onAddClick,
            )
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

@Composable
private fun CategoriesBody(
    state: CategoriesUiState,
    contentPadding: PaddingValues,
    onAction: (CategoryAction) -> Unit,
) {
    if (state.isLoading) {
        DelayedLoadingState(modifier = Modifier.fillMaxSize().padding(contentPadding))
    } else {
        CategoriesList(
            categories = state.categories,
            onAction = onAction,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
