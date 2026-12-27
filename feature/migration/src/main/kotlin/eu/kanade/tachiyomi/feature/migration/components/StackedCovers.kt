package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceGroup

private const val COVER_COUNT = 3

@Suppress("ktlint:tachi:fixed-shape") // Several beside the text of a row, smaller than the cover a row starts with.
private val CoverWidth = 30.dp

@Suppress("ktlint:tachi:fixed-shape") // As above.
private val CoverHeight = 44.dp
private val Overlap = 14.dp

// Of the card's color, so a cover stands apart from the one under it.
private val Edge = 2.dp

/** The covers of the first works of [group], each over the end of the one before it. */
@Suppress("ktlint:tachi:fixed-gap") // The covers keep their size, so what one hides of the other does too.
@Composable
internal fun StackedCovers(
    group: MigrationSourceGroup,
    modifier: Modifier = Modifier,
) {
    val shown = remember(group) { group.works.take(COVER_COUNT) }
    val shape = MaterialTheme.shapes.small

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(-Overlap)) {
        shown.forEachIndexed { index, work ->
            val edge =
                if (index == 0) {
                    Modifier
                } else {
                    Modifier.background(color = tachiCardColor(), shape = shape).padding(start = Edge)
                }

            CoverImage(
                model = sourceCover(sourceId = work.key.sourceId, url = work.coverUrl),
                contentDescription = null,
                shape = shape,
                modifier = edge.size(width = CoverWidth, height = CoverHeight),
            )
        }
    }
}
