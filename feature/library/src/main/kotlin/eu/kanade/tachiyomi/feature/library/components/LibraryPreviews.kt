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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val PreviewGap = 6.dp
private val TitleGap = 3.dp
private const val COVER_ALPHA = 0.35f
private const val BAR_ALPHA = 0.6f
private const val PAGE_ROWS = 2
private const val SHELF_COVERS = 3
private const val GRID_COLUMNS = 2
private const val LIST_ROWS = 4

/** The library drawn in [format], the same whatever its settings are. */
@Composable
internal fun FormatPreview(
    format: LibraryFormat,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PreviewGap)) {
        when (format) {
            LibraryFormat.ROW -> {
                repeat(PAGE_ROWS) { PreviewShelf() }
            }

            LibraryFormat.LIST -> {
                repeat(LIST_ROWS) { PreviewLine(modifier = Modifier.weight(1f)) }
            }

            LibraryFormat.COMFORTABLE, LibraryFormat.COMPACT -> {
                repeat(PAGE_ROWS) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(PreviewGap),
                    ) {
                        repeat(GRID_COLUMNS) {
                            PreviewCell(
                                isTitleBelow = format == LibraryFormat.COMFORTABLE,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewCell(
    isTitleBelow: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isTitleBelow) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TitleGap)) {
            PreviewCover(modifier = Modifier.weight(1f).fillMaxWidth())
            PreviewBar(modifier = Modifier.fillMaxWidth())
        }
    } else {
        Box(modifier = modifier) {
            PreviewCover(modifier = Modifier.fillMaxSize())
            PreviewBar(modifier = Modifier.align(Alignment.BottomCenter).padding(TitleGap).fillMaxWidth())
        }
    }
}

// A category's title over its covers in one row.
@Composable
private fun ColumnScope.PreviewShelf() {
    PreviewBar(modifier = Modifier.width(24.dp))
    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(TitleGap)) {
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
        PreviewCover(modifier = Modifier.width(10.dp).fillMaxHeight())
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TitleGap)) {
            PreviewBar(modifier = Modifier.fillMaxWidth())
            PreviewBar(modifier = Modifier.fillMaxWidth(fraction = 0.6f))
        }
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
private fun PreviewBar(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .height(4.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = BAR_ALPHA), CircleShape),
    )
}
