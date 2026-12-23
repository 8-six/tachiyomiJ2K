package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab

/**
 * Fades the list of one mode out under the next one, whose content fades itself in, and keeps the scroll of each. The
 * alpha goes to each draw call, so no offscreen layer is made.
 */
@Composable
internal fun RecentsModeSwitcher(
    tab: RecentsViewTab,
    content: @Composable (RecentsViewTab) -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val saved = rememberSaveableStateHolder()

    AnimatedContent(
        targetState = tab,
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        contentKey = RecentsViewTab::list,
        label = "recents mode",
    ) { shown ->
        val alpha by transition.animateFloat(
            transitionSpec = { if (isReduced) snap() else fade },
            label = "recents mode fade",
        ) { state -> if (state == EnterExitState.PostExit) 0f else 1f }

        Box(
            modifier =
                Modifier.fillMaxSize().graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    this.alpha = alpha.coerceIn(minimumValue = 0f, maximumValue = 1f)
                },
        ) {
            saved.SaveableStateProvider(shown.list()) { content(shown) }
        }
    }
}

// Grouped and All are one list that changes its sections.
private fun RecentsViewTab.list(): RecentsViewTab = if (this == RecentsViewTab.ALL) RecentsViewTab.GROUPED else this
