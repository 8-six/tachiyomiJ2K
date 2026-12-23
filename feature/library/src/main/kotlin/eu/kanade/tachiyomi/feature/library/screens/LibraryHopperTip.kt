package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val SIDES = 3
private const val WIGGLE_DELAY_MILLIS = 1250L
private const val FIRST_MILLIS = 200
private const val SWING_MILLIS = 400
private const val LAST_MILLIS = 233
private val WiggleDistance = 25.dp

/** Where the category selector shows: J2K picks a random side until it has been dragged once. */
@Composable
internal fun hopperGravity(display: LibraryDisplaySettings): Int {
    val random = rememberSaveable { Random.nextInt(SIDES) }

    return if (display.isHopperTipPending) random else display.hopperGravity
}

/** J2K's hint that the selector moves: it slides from side to side. Still under reduce motion. */
@Composable
internal fun Modifier.hopperWiggle(isPending: Boolean): Modifier {
    val offset = remember { Animatable(0f) }
    val distance = with(LocalDensity.current) { WiggleDistance.toPx() }
    val isWiggling = isPending && !LocalTachiAppearance.current.isReduceMotionEnabled

    LaunchedEffect(isWiggling, distance) {
        offset.snapTo(0f)

        if (isWiggling) {
            delay(WIGGLE_DELAY_MILLIS)
            offset.animateTo(distance, tween(FIRST_MILLIS))
            offset.animateTo(-distance, tween(SWING_MILLIS))
            offset.animateTo(distance, tween(SWING_MILLIS))
            offset.animateTo(-distance, tween(SWING_MILLIS))
            offset.animateTo(0f, tween(LAST_MILLIS))
        }
    }

    return graphicsLayer { translationX = offset.value }
}
