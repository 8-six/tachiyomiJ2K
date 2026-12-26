package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** Every Appearance choice as it is stored now. */
internal fun Preferences.loadTheme(): MainThemeState =
    MainThemeState(
        lightTheme = resolveTheme(lightTheme()),
        darkTheme = resolveDarkTheme(darkTheme()),
        nightMode = ThemeNightMode.fromStored(nightMode().get()),
        isAmoled = themeDarkAmoled().get(),
        contrast = ThemeContrast.fromLevel(colorContrast().get()),
        corners = ThemeCorners.fromLevel(cornerStyle().get()),
        font = ThemeFont.fromLevel(appFont().get()),
        density = ThemeDensity.fromLevel(uiDensity().get()),
        isReduceMotion = reduceMotion().get(),
        animationSpeed = animationSpeed().get(),
        displayScale = displayScale().get(),
        isFloatingNavBar = floatingNavBar().get(),
        paletteStyle = ThemePaletteStyle.fromLevel(paletteStyle().get()),
        colorSpec = ThemeColorSpec.fromLevel(colorSpec().get()),
    )

internal fun resolveTheme(preference: Preference<String>): Themes =
    Themes.fromStorage(preference.get())
        ?: Themes.fromStorage(preference.defaultValue())
        ?: Themes.MONET

internal fun resolveDarkTheme(preference: Preference<String>): Themes =
    Themes.resolveDark(stored = preference.get(), fallback = preference.defaultValue())
