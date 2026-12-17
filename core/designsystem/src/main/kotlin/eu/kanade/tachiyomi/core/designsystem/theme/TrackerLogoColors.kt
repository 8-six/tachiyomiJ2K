package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * The brand color J2K puts behind each tracker's logo, by the tracker's sync id. A logo that fills its own square
 * has a transparent color, as in J2K; the tracking sheet still draws it opaque, as J2K's sheet does.
 */
object TrackerLogoColors {
    private val colors =
        mapOf(
            1 to Color(0xFF2E52A2),
            2 to Color(0xFF121923),
            3 to Color(0xFF332532),
            4 to Color(0xFF282828),
            5 to Color(0xFFF09199),
            6 to Color(0x00332532),
            7 to Color(0x0092A0AD),
            8 to Color(0x0055C794),
            9 to Color.Transparent,
            10 to Color(0xFF226CBB),
            11 to Color(0xFF7C4DFF),
            12 to Color(0xFF1F1F1F),
        )

    fun forTracker(syncId: Int): Color = colors[syncId] ?: Color.Transparent
}
