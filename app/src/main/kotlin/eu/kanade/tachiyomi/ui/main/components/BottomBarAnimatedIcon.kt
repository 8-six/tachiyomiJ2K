package eu.kanade.tachiyomi.ui.main.components

import android.content.res.ColorStateList
import android.graphics.drawable.Animatable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import androidx.compose.animation.core.Animatable as ComposeAnimatable

private const val POP_START_SCALE = 0.8f

/** The two vectors of a tab and J2K's animated vectors between them; the Novels tab has none. */
internal data class BottomBarIconSet(
    @param:DrawableRes val outline: Int,
    @param:DrawableRes val filled: Int,
    @param:DrawableRes val toFilled: Int? = null,
    @param:DrawableRes val toOutline: Int? = null,
)

/**
 * J2K's tab icon: the animated vector plays when the selection changes, never on the first frame. A
 * tab without one pops in. A platform `ImageView` plays the vector, so no extra library is needed.
 * [tint] is read by the view alone, so a changing color composes nothing.
 */
@Composable
internal fun BottomBarAnimatedIcon(
    icons: BottomBarIconSet,
    isSelected: Boolean,
    tint: () -> Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val isReduced = LocalReduceMotion.current
    val pop = remember { ComposeAnimatable(1f) }
    val popSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val previous = remember { BooleanArray(1) { isSelected } }

    LaunchedEffect(isSelected) {
        if (icons.toFilled == null && isSelected != previous[0] && !isReduced) {
            pop.snapTo(POP_START_SCALE)
            pop.animateTo(targetValue = 1f, animationSpec = popSpec)
        }

        previous[0] = isSelected
    }

    AndroidView(
        factory = { context -> ImageView(context) },
        modifier =
            modifier.size(size).graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        update = { view ->
            view.imageTintList = ColorStateList.valueOf(tint().toArgb())

            val asked = icons to isSelected
            val shown = view.tag as? Pair<*, *>

            if (shown != asked) {
                val animated = if (isSelected) icons.toFilled else icons.toOutline
                val still = if (isSelected) icons.filled else icons.outline

                view.setImageResource(animated?.takeIf { shown?.first == icons && !isReduced } ?: still)
                (view.drawable as? Animatable)?.start()
                view.tag = asked
            }
        },
    )
}
