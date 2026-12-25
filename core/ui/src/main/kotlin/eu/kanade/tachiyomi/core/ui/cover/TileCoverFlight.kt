package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.domain.WorkKey

/** What the rest of a tile does while its cover is away. */
@Immutable
data class TileCoverFlight(
    /** True while the cover flies: its place stays empty, with nothing standing in for a missing cover. */
    val isMoving: Boolean = false,
    /**
     * For what lies over the cover, such as a badge: drawn above the flying cover, it leaves with its page and comes
     * back with it.
     */
    val over: Modifier = Modifier,
    /** [over] for what fills the cover, such as a title's scrim, which keeps the cover's shape up there. */
    val overCover: Modifier = Modifier,
    /** True on the way back, while the tile's own cover is the one that flies. */
    val isReturning: Boolean = false,
)

private val Still = TileCoverFlight()

private const val LANDING = 0.7f

// With the cover still far off, a badge would hang in the air.
private fun shownAt(arrival: Float): Float {
    val landed = (arrival - LANDING) / (1f - LANDING)

    // The spring goes a little past its end.
    return landed.coerceIn(minimumValue = 0f, maximumValue = 1f)
}

/** The flight of the tile of [work] at [origin], whose cover has [shape]; still for every tile but the touched one. */
@Composable
fun tileCoverFlight(
    work: WorkKey,
    origin: String,
    shape: Shape,
): TileCoverFlight {
    val selection = LocalSharedCoverSelection.current
    val isTouched by
        remember(selection, work, origin) {
            derivedStateOf { selection?.touched == SharedCoverKey(work = work, origin = origin) }
        }

    val flights = LocalCoverFlights.current.takeIf { isTouched && !LocalReduceMotion.current }
    val page = LocalSharedCoverPage.current
    // Read by the touched tile alone, so the others are not composed again as their page comes back.
    val scope = flights?.let { page?.scope }

    if (flights == null || page == null || scope == null) return Still

    val motion = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    // The cover's own motion, so what lies over it shows as the cover lands and not before.
    val arrival by
        scope.transition.animateFloat(
            transitionSpec = { page.dragSpec(LinearEasing) ?: motion },
            label = "over the cover",
        ) { state ->
            if (state == EnterExitState.Visible) ARRIVED else 0f
        }

    val key = SharedCoverKey(work = work, origin = origin)
    val part = CoverFlightPart(key = key, page = page, shape = shape, arrival = null)
    val overlaid = Modifier then CoverFlightElement(flights = flights, part = part)
    val over = overlaid.graphicsLayer { alpha = shownAt(arrival / ARRIVED) }
    val transition = scope.transition
    // The flight runs on the page's transition, which turns first, in the frame the page starts to come or go.
    val isMoving = transition.currentState != transition.targetState

    return TileCoverFlight(
        isMoving = isMoving,
        over = over,
        overCover = over.clip(shape),
        isReturning = isMoving && transition.targetState == EnterExitState.Visible,
    )
}
