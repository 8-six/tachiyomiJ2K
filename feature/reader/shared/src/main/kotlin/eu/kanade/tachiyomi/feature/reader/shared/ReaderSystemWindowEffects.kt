package eu.kanade.tachiyomi.feature.reader.shared

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * The window changes both of J2K's readers make, undone when the reader leaves: keep the screen on, hide the system
 * bars while the chrome is hidden, and lock the orientation.
 */
@Composable
fun ReaderSystemWindowEffects(
    isKeepScreenOn: Boolean,
    isSystemBarsHidden: Boolean,
    orientation: ReaderOrientation,
) {
    val view = LocalView.current
    val activity = LocalActivity.current

    DisposableEffect(view, isKeepScreenOn) {
        view.keepScreenOn = isKeepScreenOn

        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(activity, isSystemBarsHidden) {
        val controller = activity?.window?.let { window -> WindowCompat.getInsetsController(window, view) }

        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        if (isSystemBarsHidden) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }

        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    DisposableEffect(activity, orientation) {
        // Only the readers lock the orientation, and even asking for it is a call to the system.
        val locked = activity.takeIf { orientation != ReaderOrientation.FREE }

        locked?.requestedOrientation = orientation.activityOrientation

        onDispose { locked?.requestedOrientation = ReaderOrientation.FREE.activityOrientation }
    }
}
