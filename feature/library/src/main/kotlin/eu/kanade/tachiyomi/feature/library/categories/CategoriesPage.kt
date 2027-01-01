package eu.kanade.tachiyomi.feature.library.categories

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.CategoryNameDialog
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.rememberLazyReorder
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryNoResult
import eu.kanade.tachiyomi.feature.library.components.format
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.categorySectionId
import eu.kanade.tachiyomi.feature.library.state.layoutFor
import eu.kanade.tachiyomi.feature.library.state.strandedBy
import eu.kanade.tachiyomi.feature.library.state.withLayout
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val SHORT_LIST = 5
private const val EMPTY_KEY = "empty"
private const val MORE_KEY = "more"
private const val FOOTER_KEY = "footer"
private const val NEW_CATEGORY = 0L

/**
 * The page of the panel with the categories: [settings] is what comes under them. A press on one opens its menu and a
 * long press starts to select several. [onLibraryAction] runs what the library shows for itself, with the panel gone.
 */
@Suppress("LongParameterList", "LongMethod") // The library, its categories and the dialogs they open.
@Composable
internal fun CategoriesPage(
    library: LibraryUiState,
    editor: CategoriesEditor,
    onLibraryEvent: (LibraryEvent) -> Unit,
    onLibraryAction: (LibraryEvent) -> Unit,
    settings: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = editor.state
    val rows = state.categories.items
    val host = remember { SnackbarHostState() }
    var picked by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    var namingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    val selected = rows.filter { row -> row.id in picked }

    BackHandler(enabled = selected.isNotEmpty()) { picked = emptySet() }
    state.notice?.let { notice -> CategoriesNoticeEffect(notice = notice, host = host, onEvent = editor.onEvent) }

    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CategoriesPageHeader(
                state = state,
                selected = selected,
                onCreate = { namingId = NEW_CATEGORY },
                onEvent = { event ->
                    picked = emptySet()
                    editor.onEvent(event)
                },
                onLibraryAction = onLibraryAction,
                onDelete = { deletingIds = picked },
                onClose = { picked = emptySet() },
            )
            CategoriesList(
                editor = editor,
                picked = picked,
                onToggle = { id -> picked = if (id in picked) picked - id else picked + id },
                onReorder = { ids -> editor.onEvent(CategoriesEvent.Reordered(ids)) },
                settingsOf = { row -> library.settingsOf(row = row, state = state) },
                actionsOf = { row ->
                    row.menuActions(
                        library = library,
                        editor = editor,
                        onLibraryEvent = onLibraryEvent,
                        onRename = { namingId = row.id },
                        onDelete = { deletingIds = setOf(row.id) },
                    )
                },
                footer = {
                    if (rows.isNotEmpty()) {
                        CategoryStarts(
                            state = state,
                            onEvent = editor.onEvent,
                            modifier = Modifier.padding(top = LocalTachiSpacing.current.medium),
                        )
                    }

                    settings()
                },
                modifier = Modifier.weight(1f),
            )
        }

        TachiSnackbarHost(hostState = host, modifier = Modifier.align(Alignment.BottomCenter))
    }

    CategoryDialogs(
        naming = namingId,
        deleting = rows.filter { row -> row.id in deletingIds },
        rows = state.categories,
        strandedCount = { gone -> library.strandedBy(gone.flatMapTo(mutableSetOf()) { row -> row.ids }) },
        onEvent = { event ->
            if (event is CategoriesEvent.Deleted) picked = emptySet()

            editor.onEvent(event)
        },
        onClose = {
            namingId = null
            deletingIds = emptySet()
        },
    )
}

@Suppress("LongParameterList", "UnstableCollections") // The two headers and where their picks go.
@Composable
private fun CategoriesPageHeader(
    state: CategoriesUiState,
    selected: List<CategoryRow>,
    onCreate: () -> Unit,
    onEvent: (CategoriesEvent) -> Unit,
    onLibraryAction: (LibraryEvent) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    if (selected.isEmpty()) return CategoriesHeader(onCreate = onCreate)

    val isHidden = selected.all { row -> row.id in state.hiddenIds }
    val ids = selected.mapTo(mutableSetOf()) { row -> row.id }
    val everyRow = selected.flatMapTo(mutableSetOf()) { row -> row.ids }

    CategorySelectionHeader(
        count = selected.size,
        isHidden = isHidden,
        actions =
            CategorySelectionActions(
                onClose = onClose,
                onUpdate = { onLibraryAction(LibraryEvent.CategoriesUpdateRequested(everyRow)) },
                onMarkRead = { onLibraryAction(LibraryEvent.CategoriesMarkedRead(everyRow)) },
                onHide = { onEvent(CategoriesEvent.HiddenChanged(ids = ids, isHidden = !isHidden)) },
                onDelete = onDelete,
            ),
    )
}

private fun LibraryUiState.settingsOf(
    row: CategoryRow,
    state: CategoriesUiState,
): CategorySettings =
    CategorySettings(
        format = display.layoutFor(categorySectionId(row.id)).format,
        flags = state.rules.flagsFor(row.ids),
        parents = state.categories.parentOptions(row),
        isHidden = row.id in state.hiddenIds,
    )

private fun CategoryRow.menuActions(
    library: LibraryUiState,
    editor: CategoriesEditor,
    onLibraryEvent: (LibraryEvent) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
): CategoryMenuActions {
    val isHidden = id in editor.state.hiddenIds

    return CategoryMenuActions(
        onFormatPick = { format ->
            val layout = format.layout(shared = library.display.layout)

            onLibraryEvent(
                LibraryEvent.DisplaySettingsChanged(library.display.withLayout(layout, categorySectionId(id))),
            )
        },
        onFlagsChange = { flags ->
            editor.onEvent(CategoriesEvent.Edited(id = id, name = name, flags = flags, details = details))
        },
        onDetailsChange = { changed ->
            editor.onEvent(CategoriesEvent.Edited(id = id, name = name, details = changed))
        },
        onRename = onRename,
        onHide = { editor.onEvent(CategoriesEvent.HiddenChanged(ids = setOf(id), isHidden = !isHidden)) },
        onDelete = onDelete,
    )
}

@Suppress("LongParameterList", "UnstableCollections") // The rows, their picks and what comes under them.
@Composable
private fun CategoriesList(
    editor: CategoriesEditor,
    picked: Set<Long>,
    onToggle: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
    settingsOf: (CategoryRow) -> CategorySettings,
    actionsOf: (CategoryRow) -> CategoryMenuActions,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = editor.state
    val listState = rememberLazyListState()
    val reorder = rememberLazyReorder(listState) { key -> key is Long }
    val order = remember(state.categories) { CategoryOrder(state.categories) }
    val drag = remember(order, reorder) { CategoryDrag(order = order, reorder = reorder) }
    var isWhole by rememberSaveable { mutableStateOf(false) }
    // One more than a short list is no longer than the row that would open it.
    val isCut = !isWhole && order.rows.size > SHORT_LIST + 1
    val shown = if (isCut) order.rows.take(SHORT_LIST) else order.rows
    var menuId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = LocalTachiSpacing.current.medium),
    ) {
        if (order.rows.isEmpty() && !state.isLoading) {
            item(key = EMPTY_KEY) { LibraryNoResult(title = stringResource(UiR.string.ui_no_categories)) }
        }

        itemsIndexed(shown, key = { _, row -> row.id }) { index, row ->
            ReorderableCategory(index = index, drag = drag, onReorder = onReorder) { handle ->
                CategoryListItem(
                    row = row,
                    settings = settingsOf(row),
                    actions = actionsOf(row),
                    onToggle = { onToggle(row.id) },
                    isMenuOpen = row.id == menuId,
                    onMenuChange = { isOpen -> menuId = row.id.takeIf { isOpen } },
                    modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == shown.lastIndex && !isCut),
                    isSelecting = picked.isNotEmpty(),
                    isSelected = row.id in picked,
                    handleModifier = handle,
                )
            }
        }

        if (isCut) moreRow(onClick = { isWhole = true })

        // Alone on the page it would be the row the list keeps at the top, and the categories would load out of sight.
        if (!state.isLoading) item(key = FOOTER_KEY) { Column { footer() } }
    }
}

private fun LazyListScope.moreRow(onClick: () -> Unit) {
    item(key = MORE_KEY) {
        TachiListItem(
            modifier =
                tachiRowMotion()
                    .tachiCardRow(isFirst = false, isLast = true)
                    .clickable(role = Role.Button, onClick = onClick),
            colors = tachiItemColors(),
        ) {
            Text(text = stringResource(R.string.library_show_more), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Suppress("LongParameterList", "UnstableCollections") // The rows of the state and what each dialog does.
@Composable
private fun CategoryDialogs(
    naming: Long?,
    deleting: List<CategoryRow>,
    rows: CategoryRows,
    strandedCount: (List<CategoryRow>) -> Int,
    onEvent: (CategoriesEvent) -> Unit,
    onClose: () -> Unit,
) {
    if (naming != null) {
        val renamed = rows.items.firstOrNull { row -> row.id == naming }

        CategoryNameDialog(
            taken = rows.items.filter { row -> row.id != naming }.map { row -> row.name },
            onConfirm = { name ->
                onClose()
                onEvent(
                    if (renamed == null) {
                        CategoriesEvent.Created(name)
                    } else {
                        CategoriesEvent.Edited(id = renamed.id, name = name, details = renamed.details)
                    },
                )
            },
            onDismiss = onClose,
            name = renamed?.name,
        )
    }

    if (deleting.isNotEmpty()) {
        CategoryDeleteDialog(
            categories = deleting,
            strandedCount = strandedCount(deleting),
            onConfirm = {
                onClose()
                onEvent(CategoriesEvent.Deleted(deleting.mapTo(mutableSetOf()) { row -> row.id }))
            },
            onDismiss = onClose,
        )
    }
}
