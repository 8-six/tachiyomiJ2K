package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryMenuChoice
import eu.kanade.tachiyomi.feature.library.components.LibraryMenuItem
import eu.kanade.tachiyomi.feature.library.components.LibraryMenuPageItem
import eu.kanade.tachiyomi.core.ui.R as UiR

/** What can be done with a category, and a page for each thing that can be chosen for it. */
@Composable
internal fun CategoryMenu(
    row: CategoryRow,
    settings: CategorySettings,
    actions: CategoryMenuActions,
    isExpanded: Boolean,
    onDismiss: () -> Unit,
) {
    TachiDropdownMenu(expanded = isExpanded, onDismissRequest = onDismiss) {
        var opened by remember { mutableStateOf<CategoryMenuPage?>(null) }
        var tallest by remember { mutableIntStateOf(0) }
        val pick = { action: () -> Unit ->
            onDismiss()
            action()
        }

        // A shorter page would fit under the row and jump there, away from the list that opened it.
        Box(
            modifier =
                Modifier
                    .heightIn(min = with(LocalDensity.current) { tallest.toDp() })
                    .onSizeChanged { size -> tallest = tallest.coerceAtLeast(size.height) },
        ) {
            TachiMenuPages(page = opened) { page ->
                if (page == null) {
                    CategoryActions(
                        pages = CategoryMenuPage.entries.filter { offered -> offered.isOffered(settings) },
                        isHidden = settings.isHidden,
                        actions = actions,
                        onPageOpen = { chosen -> opened = chosen },
                        onPick = pick,
                    )
                } else {
                    val choice = page.choice(row = row, settings = settings, actions = actions)

                    LibraryMenuChoice(
                        title = stringResource(page.label),
                        options = choice.options,
                        selected = choice.selected,
                        onSelect = { index -> pick { choice.onSelect(index) } },
                        onBack = { opened = null },
                        icons = choice.icons,
                    )
                }
            }
        }
    }
}

@Suppress("UnstableCollections", "UnusedReceiverParameter") // Built with the menu; its column holds the rows.
@Composable
private fun ColumnScope.CategoryActions(
    pages: List<CategoryMenuPage>,
    isHidden: Boolean,
    actions: CategoryMenuActions,
    onPageOpen: (CategoryMenuPage) -> Unit,
    onPick: (() -> Unit) -> Unit,
) {
    pages.forEach { page ->
        LibraryMenuPageItem(label = stringResource(page.label), icon = page.icon, onClick = { onPageOpen(page) })
    }

    TachiMenuDivider()
    LibraryMenuItem(
        label = stringResource(R.string.library_rename),
        icon = R.drawable.ic_edit_24dp,
        onClick = { onPick(actions.onRename) },
    )
    LibraryMenuItem(
        label = stringResource(if (isHidden) R.string.library_show else R.string.library_hide),
        icon = if (isHidden) R.drawable.ic_eye_outline_24dp else R.drawable.ic_eye_off_outline_24dp,
        onClick = { onPick(actions.onHide) },
    )
    TachiMenuDivider()
    TachiMenuAction(
        label = stringResource(UiR.string.ui_delete),
        icon = painterResource(R.drawable.ic_delete_outline_24dp),
        isDestructive = true,
        onClick = { onPick(actions.onDelete) },
    )
}
