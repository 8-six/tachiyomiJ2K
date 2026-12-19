package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/** The scope the navigation host shares between two screens, or null where no transition runs. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalTachiSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The scope of the screen on show: the one that enters or leaves with the transition. */
val LocalTachiAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** The key of the cover that the screen being opened grows from, so the detail can pick it up. */
val LocalTachiSharedCoverKey = compositionLocalOf<String?> { null }

/** The key two screens use for the same cover. */
fun tachiCoverKey(
    sourceId: Long,
    path: String,
): String = "cover-$sourceId-$path"

/**
 * The Material container transform: the cover with this [key] on one screen grows into the cover with the same
 * key on the next, on the theme's spatial spring. It does nothing outside a shared transition or with reduced
 * motion.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.tachiSharedCover(key: String?): Modifier {
    val shared = LocalTachiSharedTransitionScope.current
    val animated = LocalTachiAnimatedVisibilityScope.current
    val activeKey = key.takeUnless { LocalReduceMotion.current }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()

    return if (activeKey == null || shared == null || animated == null) {
        this
    } else {
        with(shared) {
            sharedBounds(
                sharedContentState = rememberSharedContentState(key = activeKey),
                animatedVisibilityScope = animated,
                boundsTransform = { _, _ -> spec },
            )
        }
    }
}
