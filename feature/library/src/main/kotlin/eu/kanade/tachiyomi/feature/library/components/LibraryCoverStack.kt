package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers

private const val STACK_COVERS = 5
private val CoverWidth = 100.dp
private val CoverHeight = 150.dp
private val CoverOverlap = (-50).dp
private val CoverShadow = 4.dp

/** J2K's stack of the picked covers on top of a selection dialog, the first one in front. */
@Composable
internal fun LibraryCoverStack(
    covers: LibraryCovers,
    modifier: Modifier = Modifier,
) {
    val shown = covers.items.take(STACK_COVERS)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CoverOverlap, Alignment.CenterHorizontally),
    ) {
        shown.forEachIndexed { index, entry ->
            CoverImage(
                model = coverModel(entry),
                contentDescription = entry.title,
                modifier =
                    Modifier
                        .zIndex((shown.size - index).toFloat())
                        .shadow(elevation = CoverShadow, shape = MaterialTheme.shapes.medium)
                        .size(width = CoverWidth, height = CoverHeight),
            )
        }
    }
}
