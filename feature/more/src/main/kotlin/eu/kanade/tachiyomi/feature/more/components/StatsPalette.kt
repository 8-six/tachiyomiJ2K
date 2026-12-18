package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** Slice colors from the theme, so charts follow dynamic and cover-based color. */
@Composable
@ReadOnlyComposable
internal fun statsPalette(): List<Color> {
    val colors = MaterialTheme.colorScheme

    return listOf(
        colors.primary,
        colors.tertiary,
        colors.secondary,
        colors.error,
        colors.primaryContainer,
        colors.tertiaryContainer,
        colors.secondaryContainer,
        colors.outline,
    )
}
