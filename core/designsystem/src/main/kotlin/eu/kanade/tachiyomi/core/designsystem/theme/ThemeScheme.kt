package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

private val AmoledSurfaceHigh = Color(0xFF0D0D0D)
private val AmoledSurfaceHighest = Color(0xFF1A1A1A)

internal fun ColorScheme.withAmoled(amoled: Boolean): ColorScheme {
    if (!amoled) return this

    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceVariant = Color.Black,
        surfaceContainer = Color.Black,
        surfaceContainerLow = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerHigh = AmoledSurfaceHigh,
        surfaceContainerHighest = AmoledSurfaceHighest,
        surfaceDim = Color.Black,
    )
}

internal fun ColorScheme.withContrast(contrast: ThemeContrast): ColorScheme =
    when (contrast) {
        ThemeContrast.STANDARD -> {
            this
        }

        ThemeContrast.MEDIUM -> {
            copy(outlineVariant = outline)
        }

        ThemeContrast.HIGH -> {
            copy(
                onSurfaceVariant = onSurface,
                outline = onSurface,
                outlineVariant = onSurface,
            )
        }
    }
