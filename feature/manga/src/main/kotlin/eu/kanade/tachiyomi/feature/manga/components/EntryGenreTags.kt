package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader

// J2K's space between genre chips.
private val TagGap = 4.dp

// Folded, one scrolling row of tags; unfolded, all of them wrapped. A tag shown in both moves from one place to the
// other, one off the row fades in, and the block's own height animation makes the room.
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun SharedTransitionScope.GenreTags(
    header: EntryHeader,
    isExpanded: Boolean,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
    foldedEnd: @Composable () -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    // Kept over the fold: the tags it showed are the ones that move.
    val row = rememberLazyListState()
    val seen by remember(row) { derivedStateOf { row.seenKeys() } }

    AnimatedContent(
        targetState = isExpanded,
        transitionSpec = {
            val enter = if (isReduced) EnterTransition.None else fadeIn(fade)
            val exit = if (isReduced) ExitTransition.None else fadeOut(fade)

            enter togetherWith exit using SizeTransform(clip = false) { _, _ -> snap() }
        },
        label = "tags",
    ) { isOpen ->
        val tag: @Composable (String) -> Unit = { genre ->
            MovingTag(
                genre = genre,
                visibility = this@AnimatedContent,
                onGenreSearch = onGenreSearch,
                isShared = genre in seen,
                // The row leaving an unfold stands where the flow comes; what it cut would show there on its own.
                isDropped = !isOpen && isExpanded && genre !in seen,
            )
        }

        if (isOpen) {
            GenreFlow(header = header, tag = tag)
        } else {
            Row(
                modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(EntryTagsGap)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GenreRow(header = header, state = row, tag = tag, modifier = Modifier.weight(1f))
                foldedEnd()
            }
        }
    }
}

// Tags the row shows whole: one that is off screen, or cut at the row's edge, must not fly in from there.
private fun LazyListState.seenKeys(): Set<Any> =
    layoutInfo.visibleItemsInfo
        .filter { item -> item.offset >= 0 && item.offset + item.size <= layoutInfo.viewportEndOffset }
        .mapTo(mutableSetOf()) { item -> item.key }

// A tag seen in the row and the same one in the flow are one element that moves between them; the others fade.
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.MovingTag(
    genre: String,
    visibility: AnimatedVisibilityScope,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
    isShared: Boolean,
    isDropped: Boolean,
) {
    val isReduced = LocalReduceMotion.current
    val bounds = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()
    val moving =
        if (isShared) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = genre),
                animatedVisibilityScope = visibility,
                boundsTransform = { _, _ -> if (isReduced) snap() else bounds },
                renderInOverlayDuringTransition = false,
            )
        } else {
            Modifier
        }

    if (isDropped) {
        Unplaced { GenreTag(genre = genre, onGenreSearch = onGenreSearch) }
    } else {
        GenreTag(genre = genre, onGenreSearch = onGenreSearch, modifier = moving)
    }
}

// Takes the content's room without showing it, so the row's other tags stay where they are.
@Composable
private fun Unplaced(content: @Composable () -> Unit) {
    Layout(content = content) { measurables, constraints ->
        val placeables = measurables.map { measurable -> measurable.measure(constraints) }

        layout(width = placeables.maxOf { it.width }, height = placeables.maxOf { it.height }) {}
    }
}

@Composable
private fun GenreRow(
    header: EntryHeader,
    state: LazyListState,
    tag: @Composable (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A lazy row composes and measures only the tags on screen; a work with many genres made the
    // scrolling Row lay out every tag in the entry's first frame.
    LazyRow(
        state = state,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(TagGap)),
    ) {
        items(header.genres, key = { genre -> genre }, contentType = { "genre" }) { genre -> tag(genre) }
    }
}

@Composable
private fun GenreFlow(
    header: EntryHeader,
    tag: @Composable (String) -> Unit,
) {
    if (header.genres.isEmpty()) return

    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = LocalTachiSpacing.current.scaled(EntryTagsGap)),
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(TagGap)),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(TagGap)),
    ) {
        header.genres.forEach { genre -> tag(genre) }
    }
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
        Text(
            text = genre,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
