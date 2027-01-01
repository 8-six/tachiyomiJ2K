package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.Ref
import androidx.compose.ui.unit.IntSize
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFadeThrough

/**
 * One small sign in the place of another, around the same center, whenever the [contentKey] of [target] changes. Most
 * rows never change while they are on screen and a transition costs each a composition, so it is made at the first
 * change, starting from what was there.
 */
@Composable
fun <T : Any> TachiSwap(
    target: T,
    modifier: Modifier = Modifier,
    contentKey: (T) -> Any? = { it },
    content: @Composable (T) -> Unit,
) {
    val latestContent by rememberUpdatedState(content)
    // What is on screen keeps its state when it moves into the transition.
    val sign = remember { movableContentOf<T> { shown -> latestContent(shown) } }
    // What was on screen before the first change.
    val before = remember { Ref<T>().apply { value = target } }
    var hasChanged by remember { mutableStateOf(false) }

    if (!hasChanged && before.value?.let(contentKey) != contentKey(target)) hasChanged = true

    if (!hasChanged) {
        before.value = target
        Box(modifier = modifier, contentAlignment = Alignment.Center) { sign(target) }

        return
    }

    val isReduced = LocalReduceMotion.current
    val resize = if (isReduced) snap<IntSize>() else MaterialTheme.motionScheme.fastSpatialSpec()
    val state = remember { MutableTransitionState(before.value ?: target) }

    state.targetState = target

    rememberTransition(transitionState = state, label = "swap").AnimatedContent(
        modifier = modifier,
        transitionSpec = { tachiFadeThrough(isReduced) using SizeTransform(clip = false) { _, _ -> resize } },
        contentAlignment = Alignment.Center,
        contentKey = contentKey,
    ) { shown -> sign(shown) }
}
