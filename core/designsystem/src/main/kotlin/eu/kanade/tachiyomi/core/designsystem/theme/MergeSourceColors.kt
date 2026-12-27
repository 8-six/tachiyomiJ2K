package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** What tells the sources of a merged work apart. They don't follow the theme, whose colors could match one of them. */
object MergeSourceColors {
    private const val DARK_BELOW = 0.5f

    private val light =
        listOf(
            Color(0xFF1B63E6),
            Color(0xFFA64E1B),
            Color(0xFF2B7848),
            Color(0xFF7B3FB5),
            Color(0xFFB3266B),
            Color(0xFF00707C),
            Color(0xFF6E6100),
        )
    private val dark =
        listOf(
            Color(0xFFAEC6FF),
            Color(0xFFF4B59B),
            Color(0xFF9FD8B4),
            Color(0xFFDDB8FF),
            Color(0xFFFFB0CB),
            Color(0xFF86D3DE),
            Color(0xFFDCCB66),
        )

    /** The text over any of them. */
    val onSource: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark()) Color.Black else Color.White

    /** The color of the source at [index], which starts over after the last one. */
    @Composable
    @ReadOnlyComposable
    fun forIndex(index: Int): Color = (if (isDark()) dark else light).let { colors -> colors[index % colors.size] }

    @Composable
    @ReadOnlyComposable
    private fun isDark(): Boolean = MaterialTheme.colorScheme.surface.luminance() < DARK_BELOW
}
