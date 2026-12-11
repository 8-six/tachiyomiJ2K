package eu.kanade.tachiyomi.util.system

import android.app.Activity
import android.os.Build
import android.view.Display

// 8SIX -->

/**
 * Asks the system for the display's highest refresh rate at the current resolution.
 *
 * Without a request some vendors (Samsung, Xiaomi, ...) keep apps they do not know at 60 Hz even on
 * 120 Hz panels. Only modes with the current physical size are considered, so the resolution never
 * changes. The system can still lower the rate (battery saver, thermal limits, a 60 Hz setting
 * chosen by the user removes the faster modes from the list).
 */
fun Activity.requestHighestRefreshRate() {
    val window = window ?: return
    val display = currentDisplay() ?: return
    val current = display.mode
    val best =
        display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate }
            ?: return
    val attributes = window.attributes
    if (attributes.preferredDisplayModeId == best.modeId) return
    attributes.preferredDisplayModeId = best.modeId
    window.attributes = attributes
}

private fun Activity.currentDisplay(): Display? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        // Throws only for contexts not tied to a display, which an activity always is
        runCatching { display }.getOrNull()
    } else {
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay
    }
// 8SIX <--
