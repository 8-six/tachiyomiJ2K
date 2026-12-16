package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Inject
class SettingsViewModel(
    private val preferences: Preferences,
) : ViewModel() {
    private val mutableState = MutableStateFlow(load())

    val state: StateFlow<SettingsUiState> = mutableState.asStateFlow()

    fun onEvent(event: SettingsEvent) {
        mutableState.update { it.reduce(event) }
        persist(event)
    }

    private fun load(): SettingsUiState =
        SettingsUiState(
            startingTab = preferences.startingTab().get(),
            isBackToStart = preferences.backReturnsToStart().get(),
            appLanguage = AppLanguage.fromStored(preferences.appLanguage().get()),
            novelsTab = preferences.novelsTab().get(),
            isBottomNavAutoHideEnabled = preferences.hideBottomNavOnScroll().get(),
            sideNavMode = PreferenceValues.SideNavMode.fromValue(preferences.sideNavMode().get()),
            sideNavIconAlignment = preferences.sideNavIconAlignment().get(),
            isSideNavExpanded = preferences.sideNavExpanded().get(),
            lightTheme = resolveTheme(preferences.lightTheme()),
            darkTheme = resolveDarkTheme(preferences.darkTheme()),
            nightMode = ThemeNightMode.fromStored(preferences.nightMode().get()),
            isAmoled = preferences.themeDarkAmoled().get(),
            contrast = ThemeContrast.fromLevel(preferences.colorContrast().get()),
            corners = ThemeCorners.fromLevel(preferences.cornerStyle().get()),
            font = ThemeFont.fromLevel(preferences.appFont().get()),
            density = ThemeDensity.fromLevel(preferences.uiDensity().get()),
            isReduceMotion = preferences.reduceMotion().get(),
        )

    private fun resolveTheme(preference: Preference<String>): Themes =
        Themes.fromStorage(preference.get())
            ?: Themes.fromStorage(preference.defaultValue())
            ?: Themes.MONET

    private fun resolveDarkTheme(preference: Preference<String>): Themes =
        Themes.resolveDark(stored = preference.get(), fallback = preference.defaultValue())

    private fun persist(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.General -> persistGeneral(event)
            is SettingsEvent.Navigation -> persistNavigation(event)
            is SettingsEvent.Appearance -> persistAppearance(event)
        }
    }

    private fun persistGeneral(event: SettingsEvent.General) {
        when (event) {
            is SettingsEvent.StartingTabChanged -> preferences.startingTab().set(event.value)
            is SettingsEvent.BackToStartChanged -> preferences.backReturnsToStart().set(event.isEnabled)
            is SettingsEvent.AppLanguageChanged -> preferences.appLanguage().set(event.language.tag)
        }
    }

    private fun persistNavigation(event: SettingsEvent.Navigation) {
        when (event) {
            is SettingsEvent.NovelsTabChanged -> {
                preferences.novelsTab().set(event.value)
            }

            is SettingsEvent.HideBottomNavOnScrollChanged -> {
                preferences.hideBottomNavOnScroll().set(event.isEnabled)
            }

            is SettingsEvent.SideNavModeChanged -> {
                preferences.sideNavMode().set(event.mode.prefValue)
            }

            is SettingsEvent.SideNavIconAlignmentChanged -> {
                preferences.sideNavIconAlignment().set(event.alignment)
            }

            is SettingsEvent.SideNavExpandedChanged -> {
                preferences.sideNavExpanded().set(event.isExpanded)
            }
        }
    }

    private fun persistAppearance(event: SettingsEvent.Appearance) {
        when (event) {
            is SettingsEvent.LightThemeChanged -> {
                preferences.lightTheme().set(event.theme.name)
            }

            is SettingsEvent.DarkThemeChanged -> {
                preferences.darkTheme().set(event.theme.name)
            }

            is SettingsEvent.NightModeChanged -> {
                preferences.nightMode().set(ThemeNightMode.toStored(event.mode))
            }

            is SettingsEvent.AmoledChanged -> {
                preferences.themeDarkAmoled().set(event.isEnabled)
            }

            is SettingsEvent.ContrastChanged -> {
                preferences.colorContrast().set(event.contrast.ordinal)
            }

            is SettingsEvent.CornersChanged -> {
                preferences.cornerStyle().set(event.corners.ordinal)
            }

            is SettingsEvent.FontChanged -> {
                preferences.appFont().set(event.font.ordinal)
            }

            is SettingsEvent.DensityChanged -> {
                preferences.uiDensity().set(event.density.ordinal)
            }

            is SettingsEvent.ReduceMotionChanged -> {
                preferences.reduceMotion().set(event.isEnabled)
            }
        }
    }
}
