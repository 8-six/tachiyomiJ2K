package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.cover.CoverImage

private const val COVER_COUNT = 3

@Suppress("ktlint:tachi:fixed-shape") // Several beside the text of a row, smaller than the cover a row starts with.
private val CoverWidth = 30.dp

@Suppress("ktlint:tachi:fixed-shape") // As above.
private val CoverHeight = 44.dp
private val Overlap = 14.dp

// Of the card's color, so a cover stands apart from the one under it.
private val Edge = 2.dp

/** The first of [covers], each over the end of the one before it, for a row that stands for several works. */
@Suppress(
    "UnstableCollections", // A cover is any model Coil takes, and the few of a row draw at once.
    "ktlint:tachi:fixed-gap", // The covers keep their size, so what one hides of the other does too.
)
@Composable
fun TachiStackedCovers(
    covers: List<Any?>,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(-Overlap)) {
        covers.take(COVER_COUNT).forEachIndexed { index, cover ->
            val edge =
                if (index == 0) {
                    Modifier
                } else {
                    Modifier.background(color = tachiCardColor(), shape = shape).padding(start = Edge)
                }

            CoverImage(
                model = cover,
                contentDescription = null,
                shape = shape,
                modifier = edge.size(width = CoverWidth, height = CoverHeight),
            )
        }
    }
}
