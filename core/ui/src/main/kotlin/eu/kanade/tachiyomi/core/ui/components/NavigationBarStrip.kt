package eu.kanade.tachiyomi.core.ui.components

import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import java.util.WeakHashMap

// How many bars reach under the buttons of a window: one can come in before the one it replaces has left.
private val bars = WeakHashMap<Window, Int>()

/**
 * Android draws a pale strip under its three buttons so they stand out over any page. A solid bar at the bottom reaches
 * under them, where the strip would only cut it in two colors: goes in the bar, so the strip is off until it has left.
 */
@Composable
fun NavigationBarStripEffect() {
    val window = LocalActivity.current?.window

    DisposableEffect(window) {
        window?.addBar(1)

        onDispose { window?.addBar(-1) }
    }
}

private fun Window.addBar(change: Int) {
    val count = (bars[this] ?: 0) + change

    bars[this] = count
    isNavigationBarContrastEnforced = count <= 0
}
