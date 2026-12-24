package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import kotlin.math.roundToInt

// A spring ends within a hundredth of its range, which a long text would show as a last jump of several pixels; over
// this range that is a tenth of a pixel.
private const val FULL = 100f

/**
 * How far a folded block is on its way to its unfolded form, from 0 to 1. Every part of the block follows this one
 * value, so none of them moves ahead of the others. Read [fraction] in layout and drawing only.
 */
@Stable
internal class Unfolding(
    private val progress: State<Float>,
) {
    val fraction: Float
        get() = (progress.value / FULL).coerceIn(minimumValue = 0f, maximumValue = 1f)

    val isFolded by derivedStateOf { progress.value <= 0f }
    val isUnfolded by derivedStateOf { progress.value >= FULL }

    fun between(
        folded: Int,
        unfolded: Int,
    ): Int = (folded + (unfolded - folded) * fraction).roundToInt()
}

@Composable
internal fun rememberUnfolding(isExpanded: Boolean): Unfolding {
    val progress =
        animateFloatAsState(
            targetValue = if (isExpanded) FULL else 0f,
            animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.slowSpatialSpec(),
            label = "unfolding",
        )

    return remember(progress) { Unfolding(progress) }
}

/** Shows from no height to its whole one as the block unfolds. */
internal fun Modifier.unfoldsWith(unfolding: Unfolding): Modifier =
    this
        .clipToBounds()
        .graphicsLayer { alpha = unfolding.fraction }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)

            layout(width = placeable.width, height = unfolding.between(folded = 0, unfolded = placeable.height)) {
                placeable.place(x = 0, y = 0)
            }
        }

/** Leaves as the block unfolds, keeping its place. */
internal fun Modifier.fadesWith(unfolding: Unfolding): Modifier = graphicsLayer { alpha = 1f - unfolding.fraction }
