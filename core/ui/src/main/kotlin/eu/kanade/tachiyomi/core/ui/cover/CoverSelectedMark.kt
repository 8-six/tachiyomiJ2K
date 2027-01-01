// The check sits on a cover, whose size does not follow the density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionMark

private val CheckMargin = 6.dp

/** J2K's check on a picked cover: the shared selection mark in the top end corner, clear of the badges and
 * the compact title. Both the mark and its room in the cover stay fixed while the cover follows the density. */
@Composable
fun BoxScope.CoverSelectedMark(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val progress = selectionProgress(isSelected, MaterialTheme.motionScheme.fastSpatialSpec())?.value ?: 0f

    if (progress > 0f) {
        // It grows from the middle of the cover to its corner.
        Box(
            modifier =
                modifier.matchParentSize().graphicsLayer {
                    alpha = progress.coerceIn(minimumValue = 0f, maximumValue = 1f)
                    scaleX = progress
                    scaleY = progress
                },
        ) {
            TachiSelectionMark(modifier = Modifier.align(Alignment.TopEnd).padding(CheckMargin))
        }
    }
}
