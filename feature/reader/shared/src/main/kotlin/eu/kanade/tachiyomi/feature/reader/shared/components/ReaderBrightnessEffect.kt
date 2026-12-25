package eu.kanade.tachiyomi.feature.reader.shared.components

import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * J2K's custom brightness: the window's screen brightness, or null for the system's, undone when the reader leaves.
 * Without one the window is left alone, because any change to its attributes lays it out again.
 */
@Composable
fun ReaderBrightnessEffect(windowBrightness: Float?) {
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
