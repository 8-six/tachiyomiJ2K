package eu.kanade.tachiyomi.util.view

import android.view.View
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.util.system.dpToPx
import uy.kohesive.injekt.injectLazy

// 8SIX -->

/**
 * How much room list rows and grid items get: Settings → Appearance → "Density". Spacious is the app's own spacing;
 * Comfortable and Compact take a quarter and a half of the vertical room around rows away.
 */
object UiDensity {
    const val SPACIOUS = 0
    const val COMFORTABLE = 1
    const val COMPACT = 2

    private val preferences: PreferencesHelper by injectLazy()

    val level: Int get() = preferences.uiDensity().get()

    /** [spacious] dp at the current density, in pixels. */
    fun px(spacious: Int): Int =
        when (level) {
            COMFORTABLE -> spacious * 3 / 4
            COMPACT -> spacious / 2
            else -> spacious
        }.dpToPx
}

/** Sets the given margins, in dp at Spacious, to the current density. Nothing changes at Spacious. */
fun View.densityMargins(
    top: Int? = null,
    bottom: Int? = null,
    start: Int? = null,
    end: Int? = null,
) {
    if (UiDensity.level == UiDensity.SPACIOUS) return
    updateLayoutParams<ViewGroup.MarginLayoutParams> {
        top?.let { topMargin = UiDensity.px(it) }
        bottom?.let { bottomMargin = UiDensity.px(it) }
        start?.let { marginStart = UiDensity.px(it) }
        end?.let { marginEnd = UiDensity.px(it) }
    }
}

/** Sets the vertical padding, in dp at Spacious, to the current density. */
fun View.densityVerticalPadding(spacious: Int) {
    if (UiDensity.level == UiDensity.SPACIOUS) return
    updatePadding(top = UiDensity.px(spacious), bottom = UiDensity.px(spacious))
}

/** Sets the height, in dp at Spacious, to the current density: only the room above [content] dp shrinks. */
fun View.densityHeight(
    spacious: Int,
    content: Int,
) {
    if (UiDensity.level == UiDensity.SPACIOUS) return
    updateLayoutParams<ViewGroup.LayoutParams> { height = content.dpToPx + UiDensity.px(spacious - content) }
}
// 8SIX <--
