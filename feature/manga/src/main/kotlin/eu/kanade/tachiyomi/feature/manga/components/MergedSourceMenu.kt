package eu.kanade.tachiyomi.feature.manga.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent

/** What a source does in its merge: gives the details, brings new chapters, or leaves. */
@Composable
internal fun MergedSourceMenu(
    row: MergedSourceRow,
    isRemovable: Boolean,
    onEvent: (MergedSourcesEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    val pick = { event: MergedSourcesEvent ->
        isOpen = false
        onEvent(event)
    }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.entry_merged_options, row.sourceName),
            onClick = { isOpen = true },
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (!row.isInfo) {
                MenuItem(
                    label = R.string.entry_merged_info,
                    icon = painterResource(R.drawable.ic_select_all_24dp),
                    onClick = { pick(MergedSourcesEvent.InfoPicked(row.key)) },
                )
            }

            val hasUpdates = row.hasChapterUpdates

            MenuItem(
                label = if (hasUpdates) R.string.entry_merged_stop_updates else R.string.entry_merged_updates,
                icon = painterResource(if (hasUpdates) R.drawable.ic_block_24dp else R.drawable.ic_sync_24dp),
                onClick = { pick(MergedSourcesEvent.UpdatesToggled(row.key)) },
            )

            if (isRemovable) {
                MenuItem(
                    label = R.string.entry_merged_remove,
                    icon = painterResource(R.drawable.ic_delete_24dp),
                    onClick = { pick(MergedSourcesEvent.RemoveAsked(row.key)) },
                )
            }
        }
    }
}

@Composable
private fun MenuItem(
    @StringRes label: Int,
    icon: Painter,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(painter = icon, contentDescription = null) },
        onClick = onClick,
    )
}
