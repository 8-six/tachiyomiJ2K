package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/**
 * Fades content in each time [key] changes, such as loading turning into a list, instead of a hard swap.
 * The alpha goes to each draw call, so no offscreen layer is made; reduced motion shows it at once.
 */
@Composable
fun Modifier.tachiFadeIn(key: Any?): Modifier {
    val isReduced = LocalReduceMotion.current
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val alpha = remember(key) { Animatable(if (isReduced) 1f else 0f) }

    LaunchedEffect(alpha) { alpha.animateTo(targetValue = 1f, animationSpec = spec) }

    return graphicsLayer {
        compositingStrategy = CompositingStrategy.ModulateAlpha
        this.alpha = alpha.value.coerceIn(minimumValue = 0f, maximumValue = 1f)
    }
}
