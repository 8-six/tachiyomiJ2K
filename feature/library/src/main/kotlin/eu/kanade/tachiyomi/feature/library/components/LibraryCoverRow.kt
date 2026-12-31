package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

const val LIBRARY_COVER_ROW_TAG = "library_cover_row"

private val RowCoverWidth = 104.dp
private val RowTextGap = 4.dp

/**
 * A category as one row of small covers that scrolls sideways, up to the edges of the screen. [listMargin] is the room
 * the list keeps at its sides, and [edge] where the first cover starts.
 */
@Suppress("UnstableCollections") // The entries come from the screen state and change with it.
@Composable
internal fun LibraryCoverRow(
    entries: List<LibraryEntryItem>,
    listMargin: Dp,
    edge: Dp,
    modifier: Modifier = Modifier,
    tile: @Composable (LibraryEntryItem, Modifier) -> Unit,
) {
    LazyRow(
        modifier = modifier.testTag(LIBRARY_COVER_ROW_TAG).pastMargin(listMargin),
        contentPadding = PaddingValues(horizontal = edge),
    ) {
        items(items = entries, key = { entry -> "${entry.key.sourceId}|${entry.key.path}" }) { entry ->
            tile(entry, Modifier.width(RowCoverWidth))
        }
    }
}

// As wide as the list and its margins, so the covers leave at the edge of the screen.
private fun Modifier.pastMargin(margin: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = margin.roundToPx()
        val placeable =
            measurable.measure(
                constraints.copy(
                    minWidth = constraints.minWidth + extra * 2,
                    maxWidth = constraints.maxWidth + extra * 2,
                ),
            )

        layout(width = constraints.maxWidth, height = placeable.height) { placeable.place(x = -extra, y = 0) }
    }

/** The one line under a cover of [LibraryCoverRow]. */
@Composable
internal fun LibraryRowTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(top = scaled(RowTextGap)),
    )
}
