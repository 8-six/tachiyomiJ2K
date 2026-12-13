package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Tachiyomi blue, used when dynamic color is not available.
internal val TachiLightColors =
    lightColorScheme(
        primary = Color(0xFF0057CE),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD8E2FF),
        onPrimaryContainer = Color(0xFF001947),
        secondary = Color(0xFF575E71),
        secondaryContainer = Color(0xFFDBE2F9),
        onSecondaryContainer = Color(0xFF141B2C),
        background = Color(0xFFFEFBFF),
        surface = Color(0xFFFEFBFF),
    )

internal val TachiDarkColors =
    darkColorScheme(
        primary = Color(0xFFAEC6FF),
        onPrimary = Color(0xFF002E73),
        primaryContainer = Color(0xFF0043A2),
        onPrimaryContainer = Color(0xFFD8E2FF),
        secondary = Color(0xFFBFC6DC),
        secondaryContainer = Color(0xFF3F4759),
        onSecondaryContainer = Color(0xFFDBE2F9),
        background = Color(0xFF1B1B1F),
        surface = Color(0xFF1B1B1F),
    )
