package eu.kanade.tachiyomi.core.designsystem.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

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
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        isDark -> {
            DarkThemePalettes.paletteFor(theme)
        }

        else -> {
            LightThemePalettes.paletteFor(theme)
        }
    }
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
