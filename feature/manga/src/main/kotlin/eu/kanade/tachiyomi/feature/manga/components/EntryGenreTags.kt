package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader

// J2K's genre chips and the room between them.
private val TagGap = 8.dp
private val TagHeight = 28.dp
private val TagSidePadding = 16.dp

private const val FOLDED_END = "folded_end"

/**
 * Folded, one scrolling row of tags with [foldedEnd] after it; unfolded, all of them wrapped. On the way each tag the
 * row showed, whole or cut, glides from its place there to its place in the flow, and one it did not show fades in
 * where it belongs.
 */
@Suppress("ContentSlotReused") // The chevron at the end keeps no state.
@Composable
internal fun GenreTags(
    header: EntryHeader,
    unfolding: Unfolding,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
    foldedEnd: @Composable () -> Unit,
) {
    // Kept over the fold: the tags it showed are the ones that move.
    val row = rememberLazyListState()
    val gap = LocalTachiSpacing.current.scaled(TagGap)
    val modifier = Modifier.fillMaxWidth().padding(top = LocalTachiSpacing.current.scaled(EntryTagsGap))

    if (unfolding.isFolded) {
        Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
            // A lazy row composes and measures only the tags on screen; a work with many genres made the
            // scrolling Row lay out every tag in the entry's first frame.
            LazyRow(
                state = row,
                modifier = Modifier.weight(1f).fadesAtEdges(row),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                items(header.genres, key = { genre -> genre }, contentType = { "genre" }) { genre ->
                    GenreTag(genre = genre, onGenreSearch = onGenreSearch)
                }
            }

            foldedEnd()
        }
    } else if (header.genres.isNotEmpty()) {
        val gapPixels = with(LocalDensity.current) { gap.roundToPx() }

        Layout(
            content = {
                header.genres.forEach { genre -> GenreTag(genre = genre, onGenreSearch = onGenreSearch) }

                if (!unfolding.isUnfolded) Row(modifier = Modifier.layoutId(FOLDED_END)) { foldedEnd() }
            },
            modifier = modifier,
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val end = measurables.firstOrNull { it.layoutId == FOLDED_END }?.measure(loose)
            val tags = measurables.filter { it.layoutId != FOLDED_END }.map { it.measure(loose) }
            val rowHeight = maxOf(a = tags.maxOf { it.height }, b = end?.height ?: 0)
            val inFlow = flowPlaces(tags = tags, width = constraints.maxWidth, gap = gapPixels)
            val inRow = rowPlaces(tags = tags, row = row, gap = gapPixels, height = rowHeight)
            val rowWidth = constraints.maxWidth - (end?.width ?: 0)
            val flowHeight = inFlow.last().y + tags.last().height

            val height = unfolding.between(folded = rowHeight, unfolded = flowHeight)

            layout(width = constraints.maxWidth, height = height) {
                tags.forEachIndexed { index, tag ->
                    val from = inRow[index]
                    val to = inFlow[index]
                    val isGliding = from.x < rowWidth && from.x + tag.width > 0

                    if (isGliding) {
                        tag.place(
                            x = unfolding.between(folded = from.x, unfolded = to.x),
                            y = unfolding.between(folded = from.y, unfolded = to.y),
                        )
                    } else {
                        tag.placeWithLayer(position = to) { alpha = unfolding.fraction }
                    }
                }

                end?.placeWithLayer(x = rowWidth, y = (rowHeight - end.height) / 2) { alpha = 1f - unfolding.fraction }
            }
        }
    }
}

private fun flowPlaces(
    tags: List<Placeable>,
    width: Int,
    gap: Int,
): List<IntOffset> {
    var x = 0
    var y = 0
    var lineHeight = 0

    return tags.map { tag ->
        if (x > 0 && x + tag.width > width) {
            x = 0
            y += lineHeight + gap
            lineHeight = 0
        }

        IntOffset(x = x, y = y).also {
            x += tag.width + gap
            lineHeight = maxOf(a = lineHeight, b = tag.height)
        }
    }
}

// Where the scrolled row puts each tag, also those it did not compose.
private fun rowPlaces(
    tags: List<Placeable>,
    row: LazyListState,
    gap: Int,
    height: Int,
): List<IntOffset> {
    val scrolled = tags.take(row.firstVisibleItemIndex).sumOf { it.width + gap } + row.firstVisibleItemScrollOffset
    var x = -scrolled

    return tags.map { tag -> IntOffset(x = x, y = (height - tag.height) / 2).also { x += tag.width + gap } }
}

// J2K's genre chips search the work's source on a tap and every source on a long press.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GenreTag(
    genre: String,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val globalLabel = stringResource(R.string.entry_genre_search_all)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.small,
        // No minimum layout size: it would part the tags as J2K's are not. Compose still gives each one a 48dp
        // touch target, over the gaps.
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .testTag(entryGenreTag(genre))
                .combinedClickable(
                    onClickLabel = stringResource(R.string.entry_genre_search),
                    role = Role.Button,
                    onLongClickLabel = globalLabel,
                    onLongClick = { onGenreSearch(genre, true) },
                    onClick = { onGenreSearch(genre, false) },
                ),
    ) {
        Box(
            modifier =
                Modifier
                    .heightIn(min = scaled(TagHeight))
                    .padding(horizontal = scaled(TagSidePadding)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = genre,
                // As the labels of the actions over them.
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp),
                maxLines = 1,
            )
        }
    }
}
