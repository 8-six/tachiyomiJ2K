package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryMenuItem
import eu.kanade.tachiyomi.core.ui.R as UiR

private val DepthIndent = 20.dp

// The names start where those of the sources do, after the handle.
private val IconSlot = 32.dp
private val SlotEdge = 8.dp
private val ActionEdge = 4.dp

/**
 * A category row: the drag handle, the name with what it holds (a press edits it) and its menu. [handleModifier]
 * carries the drag gesture so a scroll on the rest of the row still scrolls the list.
 */
@Composable
internal fun CategoryListItem(
    row: CategoryRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier = modifier.clickable(onClick = onEdit),
        colors = tachiItemColors(),
        startEdge = SlotEdge,
        endEdge = ActionEdge,
        leadingContent = {
            Box(modifier = Modifier.size(IconSlot), contentAlignment = Alignment.Center) {
                Box(
                    modifier = handleModifier.requiredSize(TachiTokens.TouchTarget),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_drag_handle_24dp),
                        contentDescription = stringResource(UiR.string.ui_drag_to_reorder),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        supportingContent = row.contents()?.let { contents -> { Text(text = contents) } },
        trailingContent = { CategoryMenu(name = row.name, onEdit = onEdit, onDelete = onDelete) },
    ) {
        Text(
            text = row.name,
            modifier = Modifier.padding(start = scaled(DepthIndent) * row.depth),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryMenu(
    name: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.library_category_options, name),
            onClick = { isOpen = true },
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            LibraryMenuItem(
                label = stringResource(UiR.string.ui_edit),
                icon = R.drawable.ic_edit_outline_24dp,
                onClick = {
                    isOpen = false
                    onEdit()
                },
            )
            LibraryMenuItem(
                label = stringResource(UiR.string.ui_delete),
                icon = R.drawable.ic_delete_outline_24dp,
                onClick = {
                    isOpen = false
                    onDelete()
                },
            )
        }
    }
}

// "58 manga, 4 novels", or null for an empty category.
@Composable
private fun CategoryRow.contents(): String? =
    listOfNotNull(
        mangaCount.takeIf { count -> count > 0 }?.let { count ->
            pluralStringResource(id = R.plurals.library_manga_count, count = count, count)
        },
        novelCount.takeIf { count -> count > 0 }?.let { count ->
            pluralStringResource(id = R.plurals.library_novel_count, count = count, count)
        },
    ).joinToString().ifEmpty { null }
