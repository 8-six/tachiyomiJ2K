package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.BlendMode

/** J2K's `color_filter_mode` values and the PorterDuff mode its overlay view drew with. */
enum class ColorFilterMode(
    val prefValue: Int,
    val blendMode: BlendMode,
) {
    DEFAULT(prefValue = 0, blendMode = BlendMode.SrcOver),

    // Modulate is PorterDuff.Mode.MULTIPLY, which J2K used; Compose's Multiply is the separable blend.
    MULTIPLY(prefValue = 1, blendMode = BlendMode.Modulate),
    SCREEN(prefValue = 2, blendMode = BlendMode.Screen),
    OVERLAY(prefValue = 3, blendMode = BlendMode.Overlay),
    LIGHTEN(prefValue = 4, blendMode = BlendMode.Lighten),
    DARKEN(prefValue = 5, blendMode = BlendMode.Darken),
    ;

    companion object {
        fun fromPreference(value: Int): ColorFilterMode =
            entries.firstOrNull { mode -> mode.prefValue == value } ?: DEFAULT
    }
}
