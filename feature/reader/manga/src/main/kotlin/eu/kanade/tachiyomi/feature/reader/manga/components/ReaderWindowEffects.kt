package eu.kanade.tachiyomi.feature.reader.manga.components

import android.content.pm.ActivityInfo
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalView

/**
 * J2K's custom brightness: the window's screen brightness, or null for the system's, undone when the reader leaves.
 * Without one the window is left alone, because any change to its attributes lays it out again.
 */
@Composable
internal fun ReaderBrightnessEffect(windowBrightness: Float?) {
    val window = LocalActivity.current?.window

    DisposableEffect(window, windowBrightness) {
        if (windowBrightness != null) window?.setBrightness(windowBrightness)

        onDispose {
            if (windowBrightness != null) window?.setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        }
    }
}

private fun Window.setBrightness(brightness: Float) {
    attributes = attributes.apply { screenBrightness = brightness }
}

/** J2K's HDR pages: the window's HDR colour mode lets Ultra HDR pages use the screen's full brightness. */
@Composable
internal fun ReaderHdrEffect(isHdr: Boolean) {
    val activity = LocalActivity.current

    DisposableEffect(activity, isHdr) {
        val window =
            activity?.window.takeIf { isHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE }

        window?.colorMode = ActivityInfo.COLOR_MODE_HDR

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
