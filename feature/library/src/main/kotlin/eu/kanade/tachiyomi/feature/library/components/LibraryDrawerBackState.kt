package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The back gesture over the filter drawer: it follows the finger down towards the stage that back would leave it on.
 * Kept after the gesture commits, so the drawer goes on from where the finger left it instead of jumping back.
 */
@Stable
internal class LibraryDrawerBackState {
    private var from by mutableStateOf<LibraryDrawerStage?>(null)
    var progress by mutableFloatStateOf(0f)
        private set
    private val heights = mutableMapOf<LibraryDrawerStage, Int>()

    /** A sheet took the drawer's place: it leaves at once, so the two are never seen moving together. */
    var isReplaced by mutableStateOf(false)

    fun follow(
        stage: LibraryDrawerStage,
        fraction: Float,
    ) {
        from = stage
        progress = fraction.coerceIn(minimumValue = 0f, maximumValue = 1f)
    }

    fun clear() {
        from = null
        progress = 0f
    }

    /** Drops a finished gesture once the drawer is on a stage other than the one it led to. */
    fun onStageShown(stage: LibraryDrawerStage) {
        val start = from

        if (stage != LibraryDrawerStage.HIDDEN) isReplaced = false

        if (start != null && stage != start && stage != start.swipedDown()) clear()
    }

    fun onMeasured(
        stage: LibraryDrawerStage,
        height: Int,
    ) {
        if (from == null) heights[stage] = height
    }

    /** How far down the drawer sits, in pixels, at [height] and with [hiddenTravel] to leave the screen. */
    fun offset(
        height: Int,
        hiddenTravel: Float,
    ): Float {
        val target = from?.swipedDown() ?: return 0f
        val travel =
            if (target == LibraryDrawerStage.HIDDEN) {
                hiddenTravel
            } else {
                (height - (heights[target] ?: height)).coerceAtLeast(0).toFloat()
            }

        return travel * progress
    }
}
