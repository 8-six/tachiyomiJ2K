package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.core.ui.components.ReorderDrag
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.reorderActions
import eu.kanade.tachiyomi.core.ui.components.reorderHandle
import eu.kanade.tachiyomi.core.ui.components.reorderedRow
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val ORDERED_SELECTION_ROW_TAG = "ordered_selection_row_"
const val ORDERED_SELECTION_HANDLE_TAG = "ordered_selection_handle_"

/**
 * J2K's reorderable list where each entry has a switch. Dragging a handle moves its row one place each time it passes
 * half a row; screen readers get Move up and Move down on each row instead. An entry can't be turned off when that
 * would leave fewer than [minEnabled] on.
 */
@Suppress("UnstableCollections") // The dialog builds the list and labels once per change.
@Composable
internal fun ReorderableToggleList(
    items: List<OrderedSelection.Item>,
    labels: Map<String, String>,
    minEnabled: Int,
    onChange: (List<OrderedSelection.Item>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(items)
    val currentOnChange by rememberUpdatedState(onChange)
    val drag = remember { ReorderDrag() }
    val enabledCount = items.count { it.isEnabled }
    val moveLabels =
        stringResource(UiR.string.ui_move_up) to stringResource(UiR.string.ui_move_down)

    Column(modifier = modifier) {
        items.forEachIndexed { index, item ->
            key(item.key) {
                val move = { to: Int -> currentOnChange(current.moved(from = index, to = to)) }

                ToggleListRow(
                    item = item,
                    label = labels[item.key] ?: item.key,
                    onToggle =
                        { isOn: Boolean -> onChange(items.toggled(item.key, isOn)) }
                            .takeIf { !item.isEnabled || enabledCount > minEnabled },
                    handleModifier =
                        Modifier.reorderHandle(key = item.key, drag = drag) { by ->
                            val from = current.indexOfFirst { it.key == item.key }
                            val to = from + by

                            if (to in current.indices) currentOnChange(current.moved(from = from, to = to))
                        },
                    modifier =
                        Modifier
                            .reorderedRow(key = item.key, drag = drag)
                            .reorderActions(
                                labels = moveLabels,
                                index = index,
                                lastIndex = items.lastIndex,
                                onMove = move,
                            ),
                )
            }
        }
    }
}

// onToggle is null when the entry can't be turned off.
@Composable
private fun ToggleListRow(
    item: OrderedSelection.Item,
    label: String,
    onToggle: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .background(AlertDialogDefaults.containerColor)
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .testTag(ORDERED_SELECTION_ROW_TAG + item.key)
                .toggleable(
                    value = item.isEnabled,
                    enabled = onToggle != null,
                    role = Role.Switch,
                    onValueChange = { isOn -> onToggle?.invoke(isOn) },
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                handleModifier
                    .size(TachiTokens.TouchTarget)
                    .testTag(ORDERED_SELECTION_HANDLE_TAG + item.key),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle_24dp),
                contentDescription = stringResource(UiR.string.ui_drag_to_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = scaled(12.dp)),
        )
        TachiSwitch(checked = item.isEnabled, enabled = onToggle != null)
    }
}

internal fun List<OrderedSelection.Item>.moved(
    from: Int,
    to: Int,
): List<OrderedSelection.Item> = toMutableList().apply { add(to, removeAt(from)) }

private fun List<OrderedSelection.Item>.toggled(
    key: String,
    isOn: Boolean,
): List<OrderedSelection.Item> = map { if (it.key == key) it.copy(isEnabled = isOn) else it }
