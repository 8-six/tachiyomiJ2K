package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch

private class GrowingHeight {
    var animation: Animatable<IntSize, *>? = null
}

/**
 * Grows and shrinks to the content's height, for an item of a list inside a shared transition. `animateContentSize`
 * gives the list's first layout pass the final height there, so the rows under it jump ahead; this gives both passes
 * the height on screen.
 */
@Composable
internal fun Modifier.followHeight(spec: FiniteAnimationSpec<IntSize>): Modifier {
    val scope = rememberCoroutineScope()
    val growing = remember { GrowingHeight() }

    return clipToBounds().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val target = IntSize(width = placeable.width, height = placeable.height)
        val animation =
            growing.animation
                ?: Animatable(initialValue = target, typeConverter = IntSize.VectorConverter)
                    .also { growing.animation = it }

        // The first pass alone says where it goes: the second may measure content still on its way.
        if (isLookingAhead && animation.targetValue != target) {
            scope.launch { animation.animateTo(targetValue = target, animationSpec = spec) }
        }

        layout(width = placeable.width, height = animation.value.height) { placeable.place(x = 0, y = 0) }
    }
}
