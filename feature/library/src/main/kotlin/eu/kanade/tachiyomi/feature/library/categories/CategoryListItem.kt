package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

private val DepthIndent = 20.dp

// The names start where those of the sources do, under the plus and the handle alike.
private val IconSlot = 32.dp
private val SlotEdge = 8.dp
private val ActionEdge = 4.dp

/** J2K's first row, "Create new category". */
@Composable
internal fun CreateCategoryItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        colors = tachiItemColors(),
        startEdge = SlotEdge,
        leadingContent = {
            Box(modifier = Modifier.size(IconSlot), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    ) {
        Text(
            text = stringResource(R.string.library_create_new_category),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * A category row: the drag handle, the name (a press manages it) and the delete button. [handleModifier]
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
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TachiTooltip(label = stringResource(R.string.library_manage_category)) {
                    TachiIconButton(onClick = onEdit, modifier = Modifier.size(TachiTokens.TouchTarget)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_outline_24dp),
                            contentDescription = stringResource(R.string.library_manage_category),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                TachiTooltip(label = stringResource(UiR.string.ui_delete)) {
                    TachiIconButton(onClick = onDelete, modifier = Modifier.size(TachiTokens.TouchTarget)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_outline_24dp),
                            contentDescription = stringResource(UiR.string.ui_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) {
        Text(
            text = row.name,
            modifier = Modifier.padding(start = scaled(DepthIndent) * row.depth),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
