package eu.kanade.tachiyomi.feature.reader.shared

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private const val LIGHT_LUMINANCE = 0.5f

/**
 * Keeps the system bars' icons readable over the reader's own [background], which can be dark in a light app and the
 * other way around. It is null while the reader's bars, in the app's colors, stand under the icons.
 */
@Composable
fun ReaderBarIconsEffect(background: Color?) {
    val view = LocalView.current
    val window = LocalActivity.current?.window
    val hasDarkIcons = background?.let { color -> color.luminance() > LIGHT_LUMINANCE }

    DisposableEffect(window, hasDarkIcons) {
        val controller = window?.let { shown -> WindowCompat.getInsetsController(shown, view) }
        val areStatusIconsDark = controller?.isAppearanceLightStatusBars
        val areNavigationIconsDark = controller?.isAppearanceLightNavigationBars

        if (hasDarkIcons != null) {
            controller?.isAppearanceLightStatusBars = hasDarkIcons
            controller?.isAppearanceLightNavigationBars = hasDarkIcons
        }

        onDispose {
            if (hasDarkIcons != null) {
                areStatusIconsDark?.let { controller.isAppearanceLightStatusBars = it }
                areNavigationIconsDark?.let { controller.isAppearanceLightNavigationBars = it }
            }
        }
    }
}
