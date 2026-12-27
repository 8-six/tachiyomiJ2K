package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.ui.cover.LocalPageOpacity
import eu.kanade.tachiyomi.core.ui.cover.PageOpacity
import eu.kanade.tachiyomi.core.ui.transition.TachiSharedTransitionPage
import eu.kanade.tachiyomi.ui.main.NavigationPage

private const val TAB_PAGE = "tachi.tabPage"

/** Marks a route the bottom bar and the side rail belong to, so its page leaves them their room. */
internal val TabPageMetadata: Map<String, Any> = mapOf(TAB_PAGE to true)

private const val EDGE_SHADOW_ALPHA = 0.54f
private val EdgeShadowWidth = 6.dp

private const val FULL_SCREEN = "tachi.fullScreen"

/** A page that takes the whole screen and hides the system bars: a reader. */
internal val FullScreenMetadata: Map<String, Any> = mapOf(FULL_SCREEN to true)

@Composable
internal fun tachiEntryDecorators(
    motion: PageMotionState,
    tabs: KeptTabs,
): List<NavEntryDecorator<NavKey>> {
    val motionDecorator =
        remember(motion, tabs) {
            NavEntryDecorator<NavKey>(onPop = tabs::drop) { entry ->
                when {
                    entry.isSheet -> {
                        entry.Content()
                    }

                    TAB_PAGE in entry.metadata -> {
                        KeptTabPlace(tabs = tabs, entry = entry)
                    }

                    else -> {
                        val scope = LocalNavAnimatedContentScope.current
                        val opacity = remember(scope) { PageOpacity() }

                        PageMotionLayer(motion = motion, transition = scope.transition, opacity = opacity) {
                            EntryPage(entry = entry, opacity = opacity, visibilityScope = scope)
                        }
                    }
                }
            }
        }

    return listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
        motionDecorator,
    )
}

@Composable
internal fun EntryPage(
    entry: NavEntry<NavKey>,
    opacity: PageOpacity,
    visibilityScope: AnimatedVisibilityScope? = null,
) {
    TachiSharedTransitionPage(visibilityScope = visibilityScope) {
        NavigationPage(
            isTabPage = TAB_PAGE in entry.metadata,
            modifier = Modifier.fillMaxSize(),
        ) {
            val place = if (FULL_SCREEN in entry.metadata) Modifier else Modifier.keepBarSpace()

            CompositionLocalProvider(LocalPageOpacity provides opacity) {
                Box(modifier = Modifier.fillMaxSize().then(place), propagateMinConstraints = true) {
                    entry.Content()
                }
            }
        }
    }
}

/** Moves [content], a page, as [transition] comes and goes; a page without one is covered and at rest. */
@Composable
internal fun PageMotionLayer(
    motion: PageMotionState,
    transition: Transition<EnterExitState>?,
    opacity: PageOpacity,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val moving =
        if (transition == null) {
            Modifier
        } else {
            Modifier.pageMotion(motion = motion, transition = transition, opacity = opacity)
        }

    Box(modifier = modifier.fillMaxSize().then(moving)) { content() }
}

// Layer properties alone. `ModulateAlpha` applies the fade to each draw call, so no full-screen offscreen layer is
// made: those took 28 ms a frame on a Moto G53.
@Composable
private fun Modifier.pageMotion(
    motion: PageMotionState,
    transition: Transition<EnterExitState>,
    opacity: PageOpacity,
): Modifier {
    val isReduced = LocalReduceMotion.current
    val away =
        transition.animateFloat(
            transitionSpec = { pageSpec(isInstant = isReduced) },
            label = "page motion",
        ) { state -> if (state == EnterExitState.Visible) 0f else 1f }

    val isSettled =
        transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible

    SideEffect(isSettled) { if (isSettled) motion.onSettled() }

    val tab = transition.animateTabFade(isInstant = isReduced)

    val frame = remember(motion, transition, tab) { { motion.frame(transition = transition, away = away, tab = tab) } }

    SideEffect(opacity, frame) { opacity.value = { frame().alpha } }

    val shadow = MaterialTheme.colorScheme.scrim

    return drawBehind { edgeShadow(frame = frame(), color = shadow) }.graphicsLayer {
        compositingStrategy = CompositingStrategy.ModulateAlpha
        draw(frame())
    }
}

private fun PageMotionState.frame(
    transition: Transition<EnterExitState>,
    away: State<Float>,
    tab: TabFade,
): PageFrame {
    val gone = away.value

    if (kind == PageMotionKind.PREDICTIVE && transition.targetState != EnterExitState.Visible) dragged = gone

    val isEntering = transition.targetState == EnterExitState.Visible

    return when {
        kind == PageMotionKind.TAB -> {
            PageFrame(alpha = tab.alpha.value, scale = tab.scale.value)
        }

        gone == 0f -> {
            PageFrame()
        }

        else -> {
            pageFrame(
                kind = kind,
                isEntering = isEntering,
                fraction = if (isEntering) 1f - gone else gone,
                releasedAt = releasedAt,
            )
        }
    }
}

internal fun pageSpec(
    isInstant: Boolean,
    easing: Easing = LinearEasing,
): FiniteAnimationSpec<Float> = if (isInstant) snap() else tween(durationMillis = PAGE_DURATION_MILLIS, easing = easing)

private fun GraphicsLayerScope.draw(frame: PageFrame) {
    alpha = frame.alpha
    translationX = frame.left(density = this, width = size.width)
    scaleX = frame.scale
    scaleY = frame.scale
}

private fun PageFrame.left(
    density: Density,
    width: Float,
): Float = with(density) { translationDp.dp.toPx() } + translationWidths * width

// J2K's shadow of the page a finger slides off the one under it.
private fun DrawScope.edgeShadow(
    frame: PageFrame,
    color: Color,
) {
    if (frame.shadow == 0f) return

    val left = frame.left(density = this, width = size.width)
    val width = EdgeShadowWidth.toPx()

    drawRect(
        brush =
            Brush.horizontalGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = EDGE_SHADOW_ALPHA)),
                startX = left - width,
                endX = left,
            ),
        topLeft = Offset(x = left - width, y = 0f),
        size = Size(width = width, height = size.height),
        alpha = frame.shadow,
    )
}
