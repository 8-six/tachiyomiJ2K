package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

    // A color already known is there from the start; one read while the page shows fades in once.
    val progress = remember { Animatable(if (accent != null) 1f else 0f) }
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()

    LaunchedEffect(accent != null) {
        if (accent != null) progress.animateTo(targetValue = 1f, animationSpec = spec)
    }

    val scheme = themed?.let { blend(from = base, to = it, fraction = progress.value) } ?: base

    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        content()
    }
}

// Each color part of the way from the app's scheme to the cover's.
private fun blend(
    from: ColorScheme,
    to: ColorScheme,
    fraction: Float,
): ColorScheme {
    if (fraction >= 1f) return to

    fun mix(color: ColorScheme.() -> Color) = lerp(start = from.color(), stop = to.color(), fraction = fraction)

    return to.copy(
        primary = mix { primary },
        onPrimary = mix { onPrimary },
        primaryContainer = mix { primaryContainer },
        onPrimaryContainer = mix { onPrimaryContainer },
        inversePrimary = mix { inversePrimary },
        secondary = mix { secondary },
        onSecondary = mix { onSecondary },
        secondaryContainer = mix { secondaryContainer },
        onSecondaryContainer = mix { onSecondaryContainer },
        tertiary = mix { tertiary },
        onTertiary = mix { onTertiary },
        tertiaryContainer = mix { tertiaryContainer },
        onTertiaryContainer = mix { onTertiaryContainer },
        background = mix { background },
        onBackground = mix { onBackground },
        surface = mix { surface },
        onSurface = mix { onSurface },
        surfaceVariant = mix { surfaceVariant },
        onSurfaceVariant = mix { onSurfaceVariant },
        surfaceTint = mix { surfaceTint },
        inverseSurface = mix { inverseSurface },
        inverseOnSurface = mix { inverseOnSurface },
        outline = mix { outline },
        outlineVariant = mix { outlineVariant },
        surfaceBright = mix { surfaceBright },
        surfaceDim = mix { surfaceDim },
        surfaceContainer = mix { surfaceContainer },
        surfaceContainerHigh = mix { surfaceContainerHigh },
        surfaceContainerHighest = mix { surfaceContainerHighest },
        surfaceContainerLow = mix { surfaceContainerLow },
        surfaceContainerLowest = mix { surfaceContainerLowest },
    )
}
