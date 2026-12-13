package eu.kanade.tachiyomi.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * The Tachi theme. Uses the wallpaper colors (dynamic color) on Android 12 and later, and the
 * Tachi palette before that or when [dynamicColor] is false (tests and previews).
 */
@Composable
fun TachiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current

                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                TachiDarkColors
            }

            else -> {
                TachiLightColors
            }
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TachiTypography,
        shapes = TachiShapes,
        content = content,
    )
}
