package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

private val DepthIndent = 20.dp

// The names start where those of the sources do, after the handle.
private val IconSlot = 32.dp
private val SlotEdge = 8.dp
private val ActionEdge = 4.dp

private const val HIDDEN_ALPHA = 0.5f

/**
 * A category of the panel: its handle, its name with what it holds, and its menu, which a press on the row opens too.
 * While categories are being selected a checkbox takes the handle's place. [handleModifier] carries the drag, so a
 * scroll on the rest of the row still scrolls the list.
 */
@Suppress("LongParameterList") // What the row shows, its picks and its drag.
@Composable
internal fun CategoryListItem(
    row: CategoryRow,
    settings: CategorySettings,
    actions: CategoryMenuActions,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
    isSelecting: Boolean = false,
    isSelected: Boolean = false,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    TachiListItem(
        modifier =
            modifier
                .semantics { if (isSelecting) selected = isSelected }
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.library_select),
                    onLongClick = onToggle,
                    onClick = { if (isSelecting) onToggle() else isMenuOpen = true },
                ),
        colors =
            if (isSelected) ListItemDefaults.colors(containerColor = colors.secondaryContainer) else tachiItemColors(),
        startEdge = SlotEdge,
        endEdge = ActionEdge,
        leadingContent = {
            Box(modifier = Modifier.size(IconSlot), contentAlignment = Alignment.Center) {
                if (isSelecting) TachiCheckbox(checked = isSelected) else CategoryHandle(modifier = handleModifier)
            }
        },
        supportingContent = row.summary(settings.isHidden)?.let { summary -> { Text(text = summary) } },
        trailingContent =
            if (isSelecting) {
                null
            } else {
                {
                    CategoryOptions(
                        row = row,
                        settings = settings,
                        actions = actions,
                        isMenuOpen = isMenuOpen,
                        onMenuChange = { isOpen -> isMenuOpen = isOpen },
                    )
                }
            },
    ) {
        CategoryName(row = row, isHidden = settings.isHidden)
    }
}

@Composable
private fun CategoryName(
    row: CategoryRow,
    isHidden: Boolean,
) {
    Text(
        text = row.name,
        color =
            if (isHidden) MaterialTheme.colorScheme.onSurface.copy(alpha = HIDDEN_ALPHA) else Color.Unspecified,
        modifier = Modifier.padding(start = scaled(DepthIndent) * row.depth),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CategoryOptions(
    row: CategoryRow,
    settings: CategorySettings,
    actions: CategoryMenuActions,
    isMenuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
) {
    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.library_category_options, row.name),
            onClick = { onMenuChange(true) },
        )
        CategoryMenu(
            row = row,
            settings = settings,
            actions = actions,
            isExpanded = isMenuOpen,
            onDismiss = { onMenuChange(false) },
        )
    }
}

@Composable
private fun CategoryHandle(modifier: Modifier = Modifier) {
    Box(modifier = modifier.requiredSize(TachiTokens.TouchTarget), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_drag_handle_24dp),
            contentDescription = stringResource(UiR.string.ui_drag_to_reorder),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// "58 manga, 4 novels", "Hidden", or null for an empty category.
@Composable
private fun CategoryRow.summary(isHidden: Boolean): String? =
    if (isHidden) {
        stringResource(R.string.library_hidden)
    } else {
        listOfNotNull(
            mangaCount.takeIf { count -> count > 0 }?.let { count ->
                pluralStringResource(id = R.plurals.library_manga_count, count = count, count)
            },
            novelCount.takeIf { count -> count > 0 }?.let { count ->
                pluralStringResource(id = R.plurals.library_novel_count, count = count, count)
            },
        ).joinToString().ifEmpty { null }
    }
