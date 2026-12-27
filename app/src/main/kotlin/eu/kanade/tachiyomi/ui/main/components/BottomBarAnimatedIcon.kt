package eu.kanade.tachiyomi.ui.main.components

import android.content.res.ColorStateList
import android.graphics.drawable.Animatable
import android.widget.ImageView
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/**
 * J2K's tab icon: the animated vector plays when the selection changes, never on the first frame. A
 * platform `ImageView` plays the vector, so no extra library is needed.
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

    AndroidView(
        factory = { context -> ImageView(context) },
        modifier = modifier.size(size),
        update = { view ->
            view.imageTintList = ColorStateList.valueOf(tint().toArgb())

            val asked = icons to isSelected
            val shown = view.tag as? Pair<*, *>

            if (shown != asked) {
                val animated = if (isSelected) icons.toFilled else icons.toOutline
                val still = if (isSelected) icons.filled else icons.outline

                view.setImageResource(if (shown?.first == icons && !isReduced) animated else still)
                (view.drawable as? Animatable)?.start()
                view.tag = asked
            }
        },
    )
}
