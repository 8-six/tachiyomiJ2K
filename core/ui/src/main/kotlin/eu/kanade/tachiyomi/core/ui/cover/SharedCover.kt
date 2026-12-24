package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The transition that covers move in, around the pages; null where none moves them. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once by the shell around its pages.
val LocalSharedCoverTransition = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** How the page a cover is on enters and leaves. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
val LocalSharedCoverPage = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Moves this cover to the one with the same [work] and [origin] on the page that opens or closes, and back. It does
 * nothing without an origin, outside the shell's transition and with motion reduced, so the pages move as before.
 * A cover whose other end is not on screen stays with its page.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(
    work: WorkKey,
    origin: String?,
): Modifier {
    val transition = LocalSharedCoverTransition.current
    val page = LocalSharedCoverPage.current
    val isReduced = LocalReduceMotion.current

    val key = origin?.takeUnless { isReduced }?.let { place -> SharedCoverKey(work = work, origin = place) }

    if (transition == null || page == null || key == null) return this

    val bounds = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()

    return with(transition) {
        this@sharedCover.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = page,
            boundsTransform = { _, _ -> bounds },
        )
    }
}

/** The key covers are cached under, so the header shows the tile's picture at once while it loads its own. */
fun coverCacheKey(model: Any?): String? = model?.let { "cover:${if (it is SourceCover) it.url else it}" }
