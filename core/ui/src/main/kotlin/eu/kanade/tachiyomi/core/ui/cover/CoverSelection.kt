package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline

/**
 * How far a tile's selection has come in, from 0 to 1, or null while it was never picked. A tile composes while the
 * list scrolls, so it carries no animation until there is one to run.
 */
@Composable
internal fun selectionProgress(
    isSelected: Boolean,
    spec: FiniteAnimationSpec<Float>,
): Animatable<Float, AnimationVector1D>? {
    val isPickedFromStart = remember { isSelected }

    if (!remember { Latch() }.set(isNow = isSelected)) return null

    // A tile that scrolls in already picked shows it at once.
    val progress = remember { Animatable(if (isPickedFromStart) 1f else 0f) }

    LaunchedEffect(isSelected) { progress.animateTo(targetValue = if (isSelected) 1f else 0f, animationSpec = spec) }

    return progress
}

/** J2K's soft frame behind a tile of covers, which comes in as it is picked. It is drawn, so nothing else moves. */
@Composable
fun Modifier.coverSelectionFrame(isSelected: Boolean): Modifier =
    selectionFrame(
        progress = selectionProgress(isSelected, MaterialTheme.motionScheme.fastEffectsSpec()),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.large,
    )

private fun Modifier.selectionFrame(
    progress: Animatable<Float, AnimationVector1D>?,
    color: Color,
    shape: Shape,
): Modifier {
    if (progress == null) return this

    return drawWithCache {
        val outline = shape.createOutline(size = size, layoutDirection = layoutDirection, density = this)

        onDrawBehind {
            drawOutline(
                outline = outline,
                color = color,
                alpha = progress.value.coerceIn(minimumValue = 0f, maximumValue = 1f),
            )
        }
    }
}
