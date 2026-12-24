package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * Stops drawing at the top of the navigation bar, wherever the content currently sits. A half open or moving sheet has
 * its own bottom padding off screen, so without this its rows show through the three button bar. Drawing alone
 * changes: nothing is laid out again while the sheet moves.
 */
@Composable
internal fun Modifier.endsAboveNavigationBar(): Modifier {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val barHeight = WindowInsets.navigationBars.getBottom(LocalDensity.current)
    var top by remember { mutableFloatStateOf(0f) }

    return onGloballyPositioned { coordinates -> top = coordinates.positionInWindow().y }
        .drawWithContent {
            val room = (windowHeight - barHeight - top).coerceIn(minimumValue = 0f, maximumValue = size.height)

            clipRect(bottom = room) { this@drawWithContent.drawContent() }
        }
}
