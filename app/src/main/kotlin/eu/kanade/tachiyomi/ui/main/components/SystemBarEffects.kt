package eu.kanade.tachiyomi.ui.main.components

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** The system bars' icons follow the app's own theme, which can be dark on a light phone and the other way around. */
@Composable
internal fun SystemBarIconsEffect(isDark: Boolean) {
    val view = LocalView.current
    val window = LocalActivity.current?.window

    DisposableEffect(window, isDark) {
        val controller = window?.let { shown -> WindowCompat.getInsetsController(shown, view) }

        controller?.isAppearanceLightStatusBars = !isDark
        controller?.isAppearanceLightNavigationBars = !isDark

        onDispose {}
    }
}

/**
 * Android draws a pale strip under its three buttons so they stand out over any page. Over the bottom bar, which
 * reaches under them ([isCovered]), the strip only cuts the bar in two colors.
 */
@Composable
internal fun NavigationBarStripEffect(isCovered: Boolean) {
    val window = LocalActivity.current?.window

    DisposableEffect(window, isCovered) {
        window?.isNavigationBarContrastEnforced = !isCovered

        onDispose { window?.isNavigationBarContrastEnforced = true }
    }
}
