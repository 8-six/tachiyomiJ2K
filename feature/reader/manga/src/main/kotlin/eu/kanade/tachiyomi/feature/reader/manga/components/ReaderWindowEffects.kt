package eu.kanade.tachiyomi.feature.reader.manga.components

import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderOrientation

/**
 * The window changes J2K's reader activity makes, undone when the reader leaves: keep the screen on, hide the system
 * bars while the chrome is hidden, draw under the cutout and lock the orientation.
 */
@Composable
internal fun ReaderWindowEffects(
    isKeepScreenOn: Boolean,
    isSystemBarsHidden: Boolean,
    cutoutBehavior: CutoutBehavior,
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

    DisposableEffect(activity, cutoutBehavior) {
        val window = activity?.window
        val previous = window?.attributes?.layoutInDisplayCutoutMode

        window?.attributes =
            window.attributes.apply {
                layoutInDisplayCutoutMode =
                    if (cutoutBehavior == CutoutBehavior.PAD) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }

        onDispose {
            if (window != null && previous != null) {
                window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = previous }
            }
        }
    }

    DisposableEffect(activity, orientation) {
        val previous = activity?.requestedOrientation

        activity?.requestedOrientation = orientation.activityOrientation

        onDispose {
            if (activity != null && previous != null) activity.requestedOrientation = previous
        }
    }
}

/** J2K's custom brightness: the window's screen brightness, or null for the system's, undone when the reader leaves. */
@Composable
internal fun ReaderBrightnessEffect(windowBrightness: Float?) {
    val activity = LocalActivity.current

    DisposableEffect(activity, windowBrightness) {
        val window = activity?.window
        val previous = window?.attributes?.screenBrightness

        window?.attributes =
            window.attributes.apply {
                screenBrightness = windowBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }

        onDispose {
            if (window != null && previous != null) {
                window.attributes = window.attributes.apply { screenBrightness = previous }
            }
        }
    }
}

/** J2K's HDR pages: the window's HDR colour mode lets Ultra HDR pages use the screen's full brightness. */
@Composable
internal fun ReaderHdrEffect(isHdr: Boolean) {
    val activity = LocalActivity.current

    DisposableEffect(activity, isHdr) {
        val window = activity?.window.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE }

        window?.colorMode = if (isHdr) ActivityInfo.COLOR_MODE_HDR else ActivityInfo.COLOR_MODE_DEFAULT

        onDispose { window?.colorMode = ActivityInfo.COLOR_MODE_DEFAULT }
    }
}

/** HDR pages need Android 14's HDR colour mode and a display that can show HDR. */
@Composable
@ReadOnlyComposable
internal fun isHdrSupported(): Boolean {
    val display = LocalView.current.display

    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && display?.isHdr == true
}
