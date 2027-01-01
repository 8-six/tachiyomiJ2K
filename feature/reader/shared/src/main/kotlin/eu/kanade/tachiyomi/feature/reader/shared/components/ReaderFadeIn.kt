package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/** Keeps what follows the loading indicator out of sight until it [isReady], and then fades it in once. */
@Composable
fun Modifier.readerFadeIn(isReady: Boolean = true): Modifier {
    val isReduced = LocalReduceMotion.current
    val alpha = remember { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    LaunchedEffect(isReady) {
        if (isReady && isReduced) alpha.snapTo(1f)
        if (isReady) alpha.animateTo(targetValue = 1f, animationSpec = spec)
    }

    return graphicsLayer { this.alpha = alpha.value }
}
