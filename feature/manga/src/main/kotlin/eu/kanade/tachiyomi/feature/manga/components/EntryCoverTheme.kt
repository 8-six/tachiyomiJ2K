package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import eu.kanade.tachiyomi.core.ui.cover.CoverPalette

private const val DARK_LUMINANCE = 0.5f

/** J2K's `theme_manga_details`: the screen takes its colors from the cover's [accent] while one is known. */
@Composable
internal fun EntryCoverTheme(
    accent: Int?,
    content: @Composable () -> Unit,
) {
    val base = MaterialTheme.colorScheme
    val themed =
        remember(key1 = accent, key2 = base) {
            accent?.let { color ->
                val isDark = base.surface.luminance() < DARK_LUMINANCE

                CoverPalette.fromAccentColor(accent = Color(color), fallback = base, dark = isDark).scheme
            }
        }

    val scheme = themed ?: base

    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        content()
    }
}
