package eu.kanade.tachiyomi.feature.manga.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent

const val MERGED_SOURCE_HANDLE_TAG = "merged_source_handle_"

private const val COVER_RATIO = 2f / 3f

private val CoverWidth = 36.dp
private val TextGap = 12.dp
private val RowRoom = 6.dp

/**
 * A source of a merged work, as a row of the sheet's card: its handle to change the order, its cover, what it adds to
 * the merge and its menu. A tap opens the work in that source.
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
    val labels = stringResource(R.string.entry_merged_move_up) to stringResource(R.string.entry_merged_move_down)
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
                .tachiCardRow(isFirst = place.index == 0 || isDragged, isLast = isDragged)
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onOpen)
                .reorderActions(labels = labels, index = place.index, lastIndex = place.count - 1, onMove = onMoveTo)
                .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (place.isAlone) {
            Box(modifier = Modifier.width(scaled(TextGap)))
        } else {
            val onMove = { by: Int -> onEvent(MergedSourcesEvent.Moved(key = row.key, by = by)) }

            DragHandle(
                modifier =
                    Modifier
                        .testTag(MERGED_SOURCE_HANDLE_TAG + row.key.sourceId)
                        .reorderHandle(key = row.key, drag = drag, onEnd = onSettled, onMove = onMove),
            )
        }

        CoverImage(
            model = sourceCover(sourceId = row.key.sourceId, url = row.coverUrl),
            contentDescription = null,
            modifier =
                Modifier
                    .padding(vertical = LocalTachiSpacing.current.scaled(RowRoom))
                    .width(CoverWidth)
                    .aspectRatio(COVER_RATIO),
            shape = MaterialTheme.shapes.extraSmall,
        )
        MemberText(
            row = row,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = scaled(TextGap), vertical = LocalTachiSpacing.current.scaled(RowRoom)),
        )
        MergedSourceMenu(row = row, isRemovable = !place.isAlone, onEvent = onEvent)
    }
}

/** The last row of the card: opens the search whose picks join the merge. */
@Composable
internal fun AddMergedSourceRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = TachiTokens.TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(TachiTokens.TouchTarget), contentAlignment = Alignment.Center) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }

        Text(text = stringResource(R.string.entry_merged_add), style = MaterialTheme.typography.bodyLarge)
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

    Column(modifier = modifier) {
        Text(
            text = row.sourceName,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOf(chapterText(row), row.title).joinToString(separator = " • "),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (row.isInfo || !row.hasChapterUpdates || !row.isInstalled) {
            FlowRow(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(scaled(4.dp)),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!row.isInstalled) MemberNote(text = R.string.entry_source_missing, color = colors.errorContainer)

                if (row.isInfo) MemberNote(text = R.string.entry_merged_is_info, color = colors.secondaryContainer)

                if (!row.hasChapterUpdates) {
                    MemberNote(text = R.string.entry_merged_no_updates, color = colors.surfaceContainerHighest)
                }
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun chapterText(row: MergedSourceRow): String =
    if (row.usedCount < row.chapterCount) {
        pluralStringResource(
            id = R.plurals.entry_merged_chapters_used,
            count = row.chapterCount,
            row.usedCount,
            row.chapterCount,
        )
    } else {
        pluralStringResource(id = R.plurals.entry_chapter_count, count = row.chapterCount, row.chapterCount)
    }

@Composable
private fun MemberNote(
    @StringRes text: Int,
    color: Color,
) {
    Surface(shape = MaterialTheme.shapes.extraSmall, color = color) {
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = scaled(6.dp), vertical = 1.dp),
        )
    }
}
