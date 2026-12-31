// The small pages it draws keep their proportions at every density and corner setting.
@file:Suppress("ktlint:tachi:fixed-gap", "ktlint:tachi:fixed-shape")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryJump

private val PreviewGap = 6.dp
private const val COVER_ALPHA = 0.35f
private const val BAR_ALPHA = 0.6f
private const val PAGE_ROWS = 2
private const val SHELF_COVERS = 3
private const val GRID_COLUMNS = 2
private const val LIST_ROWS = 4

/** The library drawn in [format]. */
@Composable
internal fun FormatPreview(format: LibraryFormat) {
    PreviewPage {
        when (format) {
            LibraryFormat.GRID -> PreviewGrid(modifier = Modifier.weight(1f))
            LibraryFormat.ROW -> repeat(PAGE_ROWS) { PreviewShelf(modifier = Modifier.weight(1f)) }
            LibraryFormat.LIST -> repeat(LIST_ROWS) { PreviewLine(modifier = Modifier.weight(1f)) }
        }
    }
}

/** The library as [jump] offers its categories. */
@Composable
internal fun JumpPreview(jump: LibraryCategoryJump) {
    Box {
        PreviewPage {
            if (jump == LibraryCategoryJump.ROW) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    PreviewBar(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                    repeat(2) { PreviewBar(modifier = Modifier.weight(1f)) }
                }
            }

            PreviewGrid(modifier = Modifier.weight(1f))
        }

        if (jump == LibraryCategoryJump.BUTTON) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)),
            )
        }
    }
}

// A title over what the page shows.
@Composable
private fun PreviewPage(content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PreviewGap)) {
        PreviewBar(modifier = Modifier.width(36.dp))
        content()
    }
}

@Composable
private fun PreviewGrid(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PreviewGap)) {
        repeat(PAGE_ROWS) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(PreviewGap)) {
                repeat(GRID_COLUMNS) { PreviewCover(modifier = Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun PreviewShelf(modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(PreviewGap)) {
        repeat(SHELF_COVERS) { PreviewCover(modifier = Modifier.weight(1f).fillMaxHeight()) }
    }
}

@Composable
private fun PreviewLine(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PreviewGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PreviewCover(modifier = Modifier.width(12.dp).fillMaxHeight())
        PreviewBar(modifier = Modifier.width(30.dp))
    }
}

@Composable
private fun PreviewCover(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier.background(
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = COVER_ALPHA),
                RoundedCornerShape(4.dp),
            ),
    )
}

@Composable
private fun PreviewBar(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = BAR_ALPHA),
) {
    Box(
        modifier =
            modifier
                .height(5.dp)
                .background(color, CircleShape),
    )
}
