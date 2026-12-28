package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

/** What a source does in its merge: gives the details, brings new chapters, moves or leaves. */
@Composable
internal fun MergedSourceMenu(
    row: MergedSourceRow,
    place: MergedSourcePlace,
    onEvent: (MergedSourcesEvent) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    val close = { isOpen = false }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.entry_merged_options, row.sourceName),
            onClick = { isOpen = true },
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = close) {
            // One source always gives the details: picking another is what takes the mark off this one.
            MenuCheckItem(
                label = stringResource(R.string.entry_merged_info),
                isChecked = row.isInfo,
                onChange = { onEvent(MergedSourcesEvent.InfoPicked(row.key)) },
            )
            MenuCheckItem(
                label = stringResource(R.string.entry_merged_updates),
                isChecked = row.hasChapterUpdates,
                onChange = { onEvent(MergedSourcesEvent.UpdatesToggled(row.key)) },
            )
            TachiDivider()
            ActionItem(
                label = stringResource(R.string.entry_merged_open, row.sourceName),
                icon = painterResource(R.drawable.ic_open_in_webview_24dp),
                onClick = {
                    close()
                    onOpen()
                },
            )

            if (!place.isAlone) {
                MoveItems(row = row, place = place, onEvent = onEvent, onClose = close)
                TachiDivider()
                ActionItem(
                    label = stringResource(UiR.string.ui_remove),
                    icon = painterResource(R.drawable.ic_delete_24dp),
                    color = MaterialTheme.colorScheme.error,
                    onClick = {
                        close()
                        onEvent(MergedSourcesEvent.RemoveAsked(row.key))
                    },
                )
            }
        }
    }
}

@Composable
private fun MoveItems(
    row: MergedSourceRow,
    place: MergedSourcePlace,
    onEvent: (MergedSourcesEvent) -> Unit,
    onClose: () -> Unit,
) {
    val move = { by: Int ->
        onClose()
        onEvent(MergedSourcesEvent.Moved(key = row.key, by = by))
        onEvent(MergedSourcesEvent.OrderSettled)
    }

    if (!place.isFirst) {
        ActionItem(
            label = stringResource(UiR.string.ui_move_up),
            icon = rememberVectorPainter(Icons.Filled.KeyboardArrowUp),
            onClick = { move(-1) },
        )
    }

    if (!place.isLast) {
        ActionItem(
            label = stringResource(UiR.string.ui_move_down),
            icon = rememberVectorPainter(Icons.Filled.KeyboardArrowDown),
            onClick = { move(1) },
        )
    }
}

@Composable
private fun ActionItem(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    color: Color = Color.Unspecified,
) {
    TachiMenuItem(
        text = { Text(text = label, color = color) },
        leadingIcon = {
            Icon(painter = icon, contentDescription = null, tint = color.takeOrElse { LocalContentColor.current })
        },
        onClick = onClick,
    )
}
