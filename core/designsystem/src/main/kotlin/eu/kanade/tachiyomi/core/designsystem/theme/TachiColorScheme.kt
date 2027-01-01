package eu.kanade.tachiyomi.core.designsystem.theme

import android.R.color.system_neutral2_200
import android.R.color.system_neutral2_700
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

private const val HIGHEST_STEP = 0.08f
private const val VISIBLE_LINE = 1.25f
private const val LINE_STEP = 0.2f

/** The colors [theme] ships with, or the system's with dynamic color. */
@Composable
internal fun themeColorScheme(
    theme: Themes,
    isDark: Boolean,
    isDynamic: Boolean,
): ColorScheme {
    val context = LocalContext.current

    return when {
        isDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            systemColorScheme(context = context, isDark = isDark)
        }

        isDark -> {
            DarkThemePalettes.paletteFor(theme)
        }

        else -> {
            LightThemePalettes.paletteFor(theme)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun systemColorScheme(
    context: Context,
    isDark: Boolean,
): ColorScheme {
    val scheme = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    val quietText = context.getColor(if (isDark) system_neutral2_200 else system_neutral2_700)

    return scheme.withDistinctRoles(quietText = Color(quietText))
}

/**
 * One UI fills some of Material's roles with its own colors, and there secondary text is as strong as the main one, a
 * bar stands out from its page, the highest container sits below the high one and a thin line is lost on a dialog. This
 * puts those roles back in order.
 */
internal fun ColorScheme.withDistinctRoles(quietText: Color): ColorScheme {
    val isHighestInOrder =
        (surfaceContainerHighest.luminance() - surfaceContainerHigh.luminance()) *
            (surfaceContainerHigh.luminance() - background.luminance()) >= 0f
    val isLineVisible = contrastRatio(first = outlineVariant, second = surfaceContainerHigh) >= VISIBLE_LINE

    return copy(
        surface = background,
        onSurfaceVariant = if (onSurfaceVariant == onSurface) quietText else onSurfaceVariant,
        surfaceContainerHighest =
            if (isHighestInOrder) {
                surfaceContainerHighest
            } else {
                lerp(start = surfaceContainerHigh, stop = onSurface, fraction = HIGHEST_STEP)
            },
        outlineVariant =
            if (isLineVisible) {
                outlineVariant
            } else {
                lerp(start = surfaceContainerHigh, stop = onSurface, fraction = LINE_STEP)
            },
    )
}

/** [themed] as it is, or a palette grown from its primary color, with pure black and contrast applied. */
@Composable
internal fun tachiColorScheme(
    themed: ColorScheme,
    options: PaletteOptions,
): ColorScheme {
    if (options.style == ThemePaletteStyle.ORIGINAL) {
        return themed.withAmoled(options.isAmoled).withContrast(options.contrast)
    }

    val request =
        SchemeRequest(
            seed = themed.primary,
            style = options.style,
            spec = options.spec,
            isDark = options.isDark,
            contrast = options.contrast,
        )

    return remember(request) { seededColorScheme(request) }.withAmoled(options.isAmoled)
}
