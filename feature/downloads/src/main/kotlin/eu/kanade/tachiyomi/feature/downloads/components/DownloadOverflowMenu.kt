package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuLabel

/**
 * An overflow button with [count] menu entries; [item] describes entry `index` and [onSelect] receives the picked
 * index. Indices keep the parameters stable where a list of entries would not be.
 */
@Suppress("LongParameterList") // The count/item pair keeps callers with parallel entry lists simple.
@Composable
internal fun DownloadOverflowMenu(
    count: Int,
    item: (Int) -> DownloadMenuItem,
    contentDescription: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = contentDescription,
            onClick = { isExpanded = true },
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            repeat(count) { index ->
                MenuRow(
                    item = item(index),
                    isFirst = index == 0,
                    onClick = {
                        isExpanded = false
                        onSelect(index)
                    },
                )
            }
        }
    }
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // The column of the menu holds them.
@Composable
private fun MenuRow(
    item: DownloadMenuItem,
    isFirst: Boolean,
    onClick: () -> Unit,
) {
    if (item.isGroupStart && !isFirst) TachiMenuDivider()

    if (item.icon == null) {
        TachiMenuLabel(text = stringResource(item.label))
    } else {
        TachiMenuAction(
            label = stringResource(item.label),
            icon = painterResource(item.icon),
            isDestructive = item.isDestructive,
            onClick = onClick,
        )
    }
}
