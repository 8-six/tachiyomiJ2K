package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class CoverColors(
    val scheme: ColorScheme,
    val scrim: Color,
    val isDark: Boolean,
)
