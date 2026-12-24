package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Moves this cover to the one with the same [work] and [origin] on the page that opens or closes, and back, cut to
 * [shape] on the way. It does nothing without an origin, outside the shell's pages and with motion reduced, so the
 * pages move as before. A cover whose other end is not on screen stays with its page.
 */
@Composable
fun Modifier.sharedCover(
    work: WorkKey,
    origin: String?,
    shape: Shape = RectangleShape,
): Modifier {
    val flights = LocalCoverFlights.current
    val page = LocalSharedCoverPage.current
    val isReduced = LocalReduceMotion.current

    val key = origin?.takeUnless { isReduced }?.let { place -> SharedCoverKey(work = work, origin = place) }

    val transition = page?.scope?.transition

    if (flights == null || transition == null || key == null) return this

    val motion = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    // On the page's own transition, so the flight follows the back gesture and turns round with it.
    val arrival =
        transition.animateFloat(transitionSpec = { page.dragSpec(LinearEasing) ?: motion }, label = "flight") { state ->
            if (state == EnterExitState.Visible) ARRIVED else 0f
        }

    val part = CoverFlightPart(key = key, page = page, shape = shape, arrival = arrival)

    return this then CoverFlightElement(flights = flights, part = part)
}

/** The key covers are cached under, so the header shows the tile's picture at once while it loads its own. */
fun coverCacheKey(model: Any?): String? = model?.let { "cover:${if (it is SourceCover) it.url else it}" }
