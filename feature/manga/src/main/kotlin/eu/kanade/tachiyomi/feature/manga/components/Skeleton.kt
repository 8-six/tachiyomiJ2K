package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

private const val DIM = 0.6f
private const val PULSE_MILLIS = 800

/** The strength of the placeholders of content on its way; steady for a reader who turned motion off. */
@Composable
internal fun skeletonPulse(): State<Float> {
    if (LocalReduceMotion.current) return remember { mutableFloatStateOf(1f) }

    return rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = DIM,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(PULSE_MILLIS), repeatMode = RepeatMode.Reverse),
        label = "pulse",
    )
}

/** The place of one line of text or one picture; [modifier] gives its size. */
@Composable
internal fun SkeletonBar(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraSmall,
) {
    Spacer(modifier = modifier.background(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = shape))
}
