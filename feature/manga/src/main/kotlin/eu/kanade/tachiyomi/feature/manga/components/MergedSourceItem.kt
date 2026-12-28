package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.ReorderDrag
import eu.kanade.tachiyomi.core.ui.components.reorderActions
import eu.kanade.tachiyomi.core.ui.components.reorderHandle
import eu.kanade.tachiyomi.core.ui.components.reorderedRow
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val MERGED_SOURCE_HANDLE_TAG = "merged_source_handle_"

private val TextGap = 12.dp
private val RowRoom = 10.dp
private val LoneEdge = 16.dp

/**
 * A source of a merged work, as a row of the sheet's card: its handle to change the order, its color in the strip
 * over the card, the chapters it brings and its menu. A tap opens the work in that source.
 */
@Suppress("LongParameterList") // The row, where it is, and what drags, changes and opens it.
@Composable
internal fun MergedSourceItem(
    row: MergedSourceRow,
    place: MergedSourcePlace,
    drag: ReorderDrag,
    onEvent: (MergedSourcesEvent) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDragged = drag.key == row.key
    val labels = stringResource(UiR.string.ui_move_up) to stringResource(UiR.string.ui_move_down)
    val openLabel = stringResource(R.string.entry_merged_open, row.sourceName)
    val onSettled = { onEvent(MergedSourcesEvent.OrderSettled) }
    val onMoveTo = { to: Int ->
        onEvent(MergedSourcesEvent.Moved(key = row.key, by = to - place.index))
        onSettled()
    }

    Row(
        modifier =
            modifier
                .reorderedRow(key = row.key, drag = drag, elevation = 0.dp)
                // Lifted out of the card, the dragged row has all its corners.
                .tachiCardRow(isFirst = place.isFirst || isDragged, isLast = place.isLast || isDragged)
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onOpen)
                .reorderActions(labels = labels, index = place.index, lastIndex = place.count - 1, onMove = onMoveTo)
                .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (place.isAlone) {
            Box(modifier = Modifier.width(scaled(LoneEdge)))
        } else {
            val onMove = { by: Int -> onEvent(MergedSourcesEvent.Moved(key = row.key, by = by)) }

            DragHandle(
                modifier =
                    Modifier
                        .testTag(MERGED_SOURCE_HANDLE_TAG + row.key.sourceId)
                        .reorderHandle(key = row.key, drag = drag, onEnd = onSettled, onMove = onMove),
            )
        }

        SourceDot(colorIndex = row.colorIndex)
        MemberText(
            row = row,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = scaled(TextGap), vertical = LocalTachiSpacing.current.scaled(RowRoom)),
        )
        MergedSourceMenu(row = row, place = place, onEvent = onEvent, onOpen = onOpen)
    }
}

// The row's own actions move it for a screen reader, so the handle has nothing to say.
@Composable
private fun DragHandle(modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(TachiTokens.TouchTarget), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_drag_handle_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MemberText(
    row: MergedSourceRow,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val missing = stringResource(R.string.entry_source_missing).takeUnless { row.isInstalled }
    val title = row.title.takeIf { row.isNameShared }

    Column(modifier = modifier) {
        Text(
            text = row.sourceName,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOfNotNull(missing, title, chapterText(row)).joinToString(separator = " · "),
            style = MaterialTheme.typography.bodySmall,
            color = if (row.isInstalled) colors.onSurfaceVariant else colors.error,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Which chapters it brings; how many, when they have no number.
@Composable
@ReadOnlyComposable
private fun chapterText(row: MergedSourceRow): String =
    when {
        row.runs.isNotEmpty() -> {
            // Not joinToString: its lambda is not composable.
            row.runs.map { run -> rangeText(run) }.joinToString()
        }

        row.usedCount > 0 -> {
            pluralStringResource(id = R.plurals.entry_chapter_count, count = row.usedCount, row.usedCount)
        }

        else -> {
            stringResource(R.string.entry_merged_unused)
        }
    }
