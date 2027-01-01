package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** What the glyph is drawn with: each part has a value in every state, so any state can move to any other. */
@Immutable
internal data class DownloadGlyphLook(
    val outline: Color,
    val tint: Color,
    /** How much of the circle is filled, from its center. */
    val fill: Float,
    /** How much of the progress ring shows, and how far it has come. */
    val ring: Float,
    val progress: Float,
)
