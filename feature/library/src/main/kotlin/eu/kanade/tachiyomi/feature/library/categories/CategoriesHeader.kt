package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryMenuChoice
import eu.kanade.tachiyomi.feature.library.components.LibraryMenuItem
import eu.kanade.tachiyomi.feature.library.components.LibraryMenuPageItem
import eu.kanade.tachiyomi.core.ui.R as UiR

private enum class CategoriesMenuPage { ROOT, OPENING, NEW_WORKS }

/** The title over the categories, with the menu of what is chosen for all of them. */
@Composable
internal fun CategoriesHeader(
    state: CategoriesUiState,
    onCreate: () -> Unit,
    onEvent: (CategoriesEvent) -> Unit,
) {
    TachiSheetHeader(
        title = stringResource(R.string.library_your_categories),
        edge = TachiTokens.ListHorizontalMargin,
        actions = {
            HeaderMenu { onDismiss ->
                var page by remember { mutableStateOf(CategoriesMenuPage.ROOT) }

                TachiMenuPages(page = page) { shown ->
                    CategoriesMenuContent(
                        page = shown,
                        state = state,
                        onPageOpen = { opened -> page = opened },
                        onCreate = {
                            onDismiss()
                            onCreate()
                        },
                        onEvent = { event ->
                            onDismiss()
                            onEvent(event)
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun ColumnScope.CategoriesMenuContent(
    page: CategoriesMenuPage,
    state: CategoriesUiState,
    onPageOpen: (CategoriesMenuPage) -> Unit,
    onCreate: () -> Unit,
    onEvent: (CategoriesEvent) -> Unit,
) {
    val rows = state.categories.items
    val goBack = { onPageOpen(CategoriesMenuPage.ROOT) }

    when (page) {
        CategoriesMenuPage.ROOT -> {
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.library_new)) },
                leadingIcon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                onClick = onCreate,
            )
            TachiMenuDivider()
            LibraryMenuPageItem(
                label = stringResource(R.string.library_open_on),
                icon = R.drawable.ic_home_outline_24dp,
                onClick = { onPageOpen(CategoriesMenuPage.OPENING) },
            )
            LibraryMenuPageItem(
                label = stringResource(R.string.library_new_works_in),
                icon = R.drawable.ic_bookmark_outline_24dp,
                onClick = { onPageOpen(CategoriesMenuPage.NEW_WORKS) },
            )
        }

        CategoriesMenuPage.OPENING -> {
            val offered = rows.filterNot { row -> row.id in state.hiddenIds }

            LibraryMenuChoice(
                title = stringResource(R.string.library_open_on),
                options = listOf(stringResource(R.string.library_last_viewed)) + offered.map { row -> row.name },
                selected = offered.indexOfFirst { row -> row.id == state.openingId.toLong() } + 1,
                onSelect = { index ->
                    val id = if (index == 0) 0 else offered[index - 1].id.toInt()

                    onEvent(CategoriesEvent.OpeningPicked(id))
                },
                onBack = goBack,
            )
        }

        CategoriesMenuPage.NEW_WORKS -> {
            val ids = listOf(NEW_WORKS_ASK, 0) + rows.map { row -> row.id.toInt() }

            LibraryMenuChoice(
                title = stringResource(R.string.library_new_works_in),
                options =
                    listOf(
                        stringResource(R.string.library_ask),
                        stringResource(R.string.library_category_default),
                    ) + rows.map { row -> row.name },
                // Every value that names no category asks, as a deleted category's does.
                selected = ids.indexOf(state.newWorksId).coerceAtLeast(0),
                onSelect = { index -> onEvent(CategoriesEvent.NewWorksPicked(ids[index])) },
                onBack = goBack,
            )
        }
    }
}

/**
 * The header while [count] categories with [workCount] works are selected; [isHidden] says that all of them are out of
 * the library.
 */
@Composable
internal fun CategorySelectionHeader(
    count: Int,
    workCount: Int,
    isHidden: Boolean,
    actions: CategorySelectionActions,
) {
    TachiSheetHeader(
        title = pluralStringResource(id = R.plurals.library_selected_count, count = count, count),
        edge = TachiTokens.ListHorizontalMargin,
        navigation = {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(UiR.string.ui_selection_close),
                onClick = actions.onClose,
            )
        },
        actions = {
            HeaderMenu { onDismiss ->
                val pick = { action: () -> Unit ->
                    onDismiss()
                    action()
                }

                LibraryMenuItem(
                    label = stringResource(R.string.library_update),
                    icon = R.drawable.ic_refresh_24dp,
                    onClick = { pick(actions.onUpdate) },
                )
                LibraryMenuItem(
                    label = pluralStringResource(id = R.plurals.library_mark_as_read, count = workCount),
                    icon = R.drawable.ic_done_all_24dp,
                    onClick = { pick(actions.onMarkRead) },
                )
                LibraryMenuItem(
                    label = stringResource(if (isHidden) R.string.library_show else R.string.library_hide),
                    icon = if (isHidden) R.drawable.ic_eye_outline_24dp else R.drawable.ic_eye_off_outline_24dp,
                    onClick = { pick(actions.onHide) },
                )
                TachiMenuDivider()
                LibraryMenuItem(
                    label = stringResource(UiR.string.ui_delete),
                    icon = R.drawable.ic_delete_outline_24dp,
                    onClick = { pick(actions.onDelete) },
                )
            }
        },
    )
}

@Composable
private fun HeaderMenu(content: @Composable ColumnScope.(onDismiss: () -> Unit) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val close = { isOpen = false }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isOpen = true },
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = close) { content(close) }
    }
}
