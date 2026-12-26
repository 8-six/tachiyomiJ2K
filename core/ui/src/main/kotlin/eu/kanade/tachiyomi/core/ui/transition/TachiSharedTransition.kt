package eu.kanade.tachiyomi.core.ui.transition

import android.content.Context
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import android.R as AndroidR

private const val FALLBACK_ENTER_MILLIS = 500
private const val FALLBACK_RETURN_MILLIS = 400

@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once by the shell.
private val LocalTachiSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
private val LocalTachiSharedTransitionPage = staticCompositionLocalOf<TachiSharedTransitionPageState?> { null }

@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once by the shell.
private val LocalTachiSharedTransitionDirection =
    staticCompositionLocalOf<() -> TachiSharedTransitionDirection> {
        { TachiSharedTransitionDirection.FORWARD }
    }

/** The page a part belongs to. Kept stable while the page's scope changes, so the page itself is not recomposed. */
@Stable
private class TachiSharedTransitionPageState(
    scope: AnimatedVisibilityScope? = null,
) {
    var scope by mutableStateOf(scope)
}

/**
 * The shared transition scope of the whole shell. It wraps both the navigation display and the pages it keeps, so a
 * row of one page and the reader that covers it share one layout.
 */
@Composable
fun TachiSharedTransitionLayout(
    direction: () -> TachiSharedTransitionDirection,
    modifier: Modifier = Modifier,
    content: @Composable (SharedTransitionScope) -> Unit,
) {
    SharedTransitionLayout(modifier = modifier) {
        val scope = this

        CompositionLocalProvider(
            LocalTachiSharedTransitionScope provides scope,
            LocalTachiSharedTransitionDirection provides direction,
        ) {
            content(scope)
        }
    }
}

/** Gives a page's parts the visibility scope of the page, which the shell owns. */
@Suppress("ModifierMissing") // Only provides the scope; the page keeps its own layout.
@Composable
fun TachiSharedTransitionPage(
    visibilityScope: AnimatedVisibilityScope?,
    content: @Composable () -> Unit,
) {
    val page = remember { TachiSharedTransitionPageState() }

    page.scope = visibilityScope

    CompositionLocalProvider(LocalTachiSharedTransitionPage provides page, content = content)
}

/**
 * Marks this part as the shared bounds of [key], using the J2K MaterialContainerTransform durations from the
 * Android animation resources. Without a shell scope, a page scope, a key, or with reduced motion, it does nothing.
 */
@Composable
fun Modifier.tachiSharedBounds(key: Any?): Modifier {
    val scope = LocalTachiSharedTransitionScope.current
    val page = LocalTachiSharedTransitionPage.current?.scope?.takeUnless { LocalReduceMotion.current }

    if (scope == null || page == null || key == null) return this

    val context = LocalContext.current
    val enterMillis =
        remember(context) {
            animationDurationMillis(
                context = context,
                resourceId = AndroidR.integer.config_longAnimTime,
                fallback = FALLBACK_ENTER_MILLIS,
            )
        }

    val returnMillis =
        remember(context) {
            animationDurationMillis(
                context = context,
                resourceId = AndroidR.integer.config_mediumAnimTime,
                fallback = FALLBACK_RETURN_MILLIS,
            )
        }

    val direction = LocalTachiSharedTransitionDirection.current
    val durationMillis = {
        if (direction() == TachiSharedTransitionDirection.RETURNING) returnMillis else enterMillis
    }

    val sharedState = scope.rememberSharedContentState(key = key)

    if (sharedState.isMatchFound) {
        HoldPageTransition(page = page, durationMillis = durationMillis)
    }

    val base = this

    return with(scope) {
        base.sharedBounds(
            sharedContentState = sharedState,
            animatedVisibilityScope = page,
            boundsTransform = BoundsTransform { _, _ -> tween(durationMillis = durationMillis()) },
        )
    }
}

// Compose keeps a departing page while its transition runs. The shared bounds may outlast the page's own motion, so a
// matched pair keeps the page alive until its bounds reach the other side.
@Composable
private fun HoldPageTransition(
    page: AnimatedVisibilityScope,
    durationMillis: () -> Int,
) {
    page.transition.animateFloat(
        transitionSpec = { tween(durationMillis = durationMillis()) },
        label = "shared bounds page",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
}

private fun animationDurationMillis(
    context: Context,
    resourceId: Int,
    fallback: Int,
): Int =
    runCatching { context.resources.getInteger(resourceId) }
        .getOrDefault(fallback)
        .takeIf { millis -> millis > 0 }
        ?: fallback
