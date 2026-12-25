package eu.kanade.tachiyomi.ui.navigation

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverPage
import eu.kanade.tachiyomi.core.ui.cover.SharedCoverPage
import eu.kanade.tachiyomi.core.ui.cover.sharedCoverPage
import eu.kanade.tachiyomi.ui.main.NavigationPage

private const val TAB_PAGE = "tachi.tabPage"

/** Marks a route the bottom bar and the side rail belong to, so its page leaves them their room. */
internal val TabPageMetadata: Map<String, Any> = mapOf(TAB_PAGE to true)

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
                if (TAB_PAGE in entry.metadata) {
                    KeptTabPlace(tabs = tabs, motion = motion, entry = entry)
                } else {
                    val scope = LocalNavAnimatedContentScope.current
                    val page = remember(scope) { SharedCoverPage(scope = scope, dragSpec = motion::dragSpec) }

                    PageMotionLayer(motion = motion, transition = scope.transition) {
                        EntryPage(entry = entry, page = page)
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
    page: SharedCoverPage,
) {
    NavigationPage(
        isTabPage = TAB_PAGE in entry.metadata,
        modifier = Modifier.fillMaxSize().sharedCoverPage(page),
    ) {
        val place = if (FULL_SCREEN in entry.metadata) Modifier else Modifier.keepBarSpace()

        CompositionLocalProvider(LocalSharedCoverPage provides page) {
            Box(modifier = Modifier.fillMaxSize().then(place), propagateMinConstraints = true) {
                entry.Content()
            }
        }
    }
}

/** Moves [content] as the page of [transition] comes and goes; a page without one is covered and at rest. */
@Composable
internal fun PageMotionLayer(
    motion: PageMotionState,
    transition: Transition<EnterExitState>?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val moving = if (transition == null) Modifier else Modifier.pageMotion(motion = motion, transition = transition)

    Box(modifier = modifier.fillMaxSize().then(moving)) { content() }
}

// The page is moved in its drawing: a layer that moves has Compose work out the place of everything on the page again
// in each frame, 13% of a slow frame on a Moto G53. `ModulateAlpha` applies the fade to each draw call, so no
// full-screen offscreen layer is made: those took 28 ms a frame there.
@Composable
private fun Modifier.pageMotion(
    motion: PageMotionState,
    transition: Transition<EnterExitState>,
): Modifier {
    val isReduced = LocalReduceMotion.current
    val away by transition.animateFloat(
        transitionSpec = { pageSpec(isInstant = isReduced) },
        label = "page motion",
    ) { state -> if (state == EnterExitState.Visible) 0f else 1f }

    val isSettled =
        transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible

    SideEffect(isSettled) { if (isSettled) motion.onSettled() }

    val tab = transition.animateTabFade(isInstant = isReduced)

    val frame = {
        if (motion.kind == PageMotionKind.TAB) {
            PageFrame(alpha = tab.alpha.value, scale = tab.scale.value)
        } else if (away != 0f) {
            val isEntering = transition.targetState == EnterExitState.Visible

            pageFrame(
                kind = motion.kind,
                isEntering = isEntering,
                fraction = if (isEntering) 1f - away else away,
            )
        } else {
            PageFrame()
        }
    }

    // The outer layer alone is recorded again as the page moves.
    return graphicsLayer {}
        .drawWithContent { drawMoved(frame()) }
        .graphicsLayer { show(frame()) }
}

internal fun pageSpec(
    isInstant: Boolean,
    easing: Easing = LinearEasing,
): FiniteAnimationSpec<Float> = if (isInstant) snap() else tween(durationMillis = PAGE_DURATION_MILLIS, easing = easing)

private fun ContentDrawScope.drawMoved(frame: PageFrame) {
    val aside = frame.translationDp.dp.toPx()

    withTransform({
        translate(left = aside)
        scale(scaleX = frame.scale, scaleY = frame.scale)
    }) {
        this@drawMoved.drawContent()
    }
}

private fun GraphicsLayerScope.show(frame: PageFrame) {
    compositingStrategy = CompositingStrategy.ModulateAlpha
    alpha = frame.alpha

    if (frame.cornerDp > 0f) {
        shape = RoundedCornerShape(frame.cornerDp.dp)
        clip = true
    }
}
