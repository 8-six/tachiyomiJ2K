package eu.kanade.tachiyomi.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
class MainViewModel(
    private val preferences: Preferences,
    novelAvailability: NovelAvailability,
    navigationBadges: NavigationBadges,
) : ViewModel() {
    private val mutableState = MutableStateFlow(loadState())

    val state: StateFlow<MainUiState> = mutableState.asStateFlow()

    init {
        observePreferences()
        observeTheme()
        observe(navigationBadges.changes()) { badges -> onEvent(MainEvent.BadgesChanged(badges)) }
        viewModelScope.launch {
            novelAvailability.available.collect { available ->
                onEvent(MainEvent.NovelAvailabilityChanged(available))
            }
        }
    }

    fun onEvent(event: MainEvent) {
        // J2K has no Upcoming view to store, so opening it leaves the picked one.
        if (event is MainEvent.RecentsViewPicked && event.destination.recentsViewType == null) return

        mutableState.update { it.reduce(event) }

        if (event is MainEvent.RecentsViewPicked) {
            event.destination.recentsViewType?.let(preferences.recentsViewType()::set)
        } else if (event is MainEvent.DestinationShown) {
            event.destination?.let(::trackStartingTab)
        } else if (event is MainEvent.SideNavExpandedChanged) {
            persistSideNavExpanded(event.isExpanded)
        }
    }

    private fun loadState(): MainUiState {
        val novelsTab = preferences.novelsTab().get()
        val startingTab = preferences.startingTab().get()

        return MainUiState(
            startingTab = startingTab,
            recentsView = MainDestination.ofRecentsViewType(preferences.recentsViewType().get()),
            isBackToStart = preferences.backReturnsToStart().get(),
            novelsTab = novelsTab,
            navLabels = preferences.navLabels().get(),
            isBottomNavAutoHideEnabled = preferences.hideBottomNavOnScroll().get(),
            sideNavMode = PreferenceValues.SideNavMode.fromValue(preferences.sideNavMode().get()),
            sideNavIconAlignment = preferences.sideNavIconAlignment().get(),
            isSideNavExpanded = preferences.sideNavExpanded().get(),
            appLanguage = AppLanguage.fromStored(preferences.appLanguage().get()),
            isIncognito = preferences.incognitoMode().get(),
            theme = loadTheme(),
        )
    }

    private fun loadTheme(): MainThemeState =
        MainThemeState(
            lightTheme = resolveTheme(preferences.lightTheme()),
            darkTheme = resolveDarkTheme(preferences.darkTheme()),
            nightMode = ThemeNightMode.fromStored(preferences.nightMode().get()),
            isAmoled = preferences.themeDarkAmoled().get(),
            contrast = ThemeContrast.fromLevel(preferences.colorContrast().get()),
            corners = ThemeCorners.fromLevel(preferences.cornerStyle().get()),
            font = ThemeFont.fromLevel(preferences.appFont().get()),
            density = ThemeDensity.fromLevel(preferences.uiDensity().get()),
            isReduceMotion = preferences.reduceMotion().get(),
            animationSpeed = preferences.animationSpeed().get(),
            displayScale = preferences.displayScale().get(),
            isFloatingNavBar = preferences.floatingNavBar().get(),
            paletteStyle = ThemePaletteStyle.fromLevel(preferences.paletteStyle().get()),
            colorSpec = ThemeColorSpec.fromLevel(preferences.colorSpec().get()),
        )

    private fun observePreferences() {
        observe(preferences.startingTab().changes()) { onEvent(MainEvent.StartingTabChanged(it)) }
        observe(preferences.backReturnsToStart().changes()) { onEvent(MainEvent.BackToStartChanged(it)) }
        observe(preferences.novelsTab().changes()) { onEvent(MainEvent.NovelsTabChanged(it)) }
        observe(preferences.navLabels().changes()) { onEvent(MainEvent.NavLabelsChanged(it)) }
        observe(preferences.hideBottomNavOnScroll().changes()) {
            onEvent(MainEvent.HideBottomNavOnScrollChanged(it))
        }

        observe(preferences.sideNavMode().changes()) {
            onEvent(MainEvent.SideNavModeChanged(PreferenceValues.SideNavMode.fromValue(it)))
        }

        observe(preferences.sideNavIconAlignment().changes()) {
            onEvent(MainEvent.SideNavIconAlignmentChanged(it))
        }

        observe(preferences.incognitoMode().changes()) { onEvent(MainEvent.IncognitoChanged(it)) }
        observe(preferences.sideNavExpanded().changes()) { onEvent(MainEvent.SideNavExpandedChanged(it)) }
        observe(preferences.appLanguage().changes()) {
            onEvent(MainEvent.AppLanguageChanged(AppLanguage.fromStored(it)))
        }
    }

    private fun observeTheme() {
        observe(preferences.lightTheme().changes()) {
            updateTheme { theme -> theme.copy(lightTheme = resolveTheme(preferences.lightTheme())) }
        }

        observe(preferences.darkTheme().changes()) {
            updateTheme { theme -> theme.copy(darkTheme = resolveDarkTheme(preferences.darkTheme())) }
        }

        observe(preferences.nightMode().changes()) {
            updateTheme { theme -> theme.copy(nightMode = ThemeNightMode.fromStored(preferences.nightMode().get())) }
        }

        observe(preferences.themeDarkAmoled().changes()) {
            updateTheme { theme -> theme.copy(isAmoled = preferences.themeDarkAmoled().get()) }
        }

        observe(preferences.colorContrast().changes()) {
            updateTheme { theme -> theme.copy(contrast = ThemeContrast.fromLevel(preferences.colorContrast().get())) }
        }

        observe(preferences.cornerStyle().changes()) {
            updateTheme { theme -> theme.copy(corners = ThemeCorners.fromLevel(preferences.cornerStyle().get())) }
        }

        observe(preferences.appFont().changes()) {
            updateTheme { theme -> theme.copy(font = ThemeFont.fromLevel(preferences.appFont().get())) }
        }

        observe(preferences.uiDensity().changes()) {
            updateTheme { theme -> theme.copy(density = ThemeDensity.fromLevel(preferences.uiDensity().get())) }
        }

        observe(preferences.reduceMotion().changes()) {
            updateTheme { theme -> theme.copy(isReduceMotion = preferences.reduceMotion().get()) }
        }

        observe(
            merge(
                preferences.animationSpeed().changes(),
                preferences.displayScale().changes(),
                preferences.floatingNavBar().changes(),
                preferences.paletteStyle().changes(),
                preferences.colorSpec().changes(),
            ),
        ) {
            updateTheme { theme ->
                theme.copy(
                    animationSpeed = preferences.animationSpeed().get(),
                    displayScale = preferences.displayScale().get(),
                    isFloatingNavBar = preferences.floatingNavBar().get(),
                    paletteStyle = ThemePaletteStyle.fromLevel(preferences.paletteStyle().get()),
                    colorSpec = ThemeColorSpec.fromLevel(preferences.colorSpec().get()),
                )
            }
        }
    }

    private fun <T> observe(
        flow: Flow<T>,
        onValue: (T) -> Unit,
    ) {
        viewModelScope.launch {
            flow.collect(onValue)
        }
    }

    private fun updateTheme(transform: (MainThemeState) -> MainThemeState) {
        onEvent(MainEvent.ThemeChanged(theme = transform(mutableState.value.theme)))
    }

    private fun resolveTheme(preference: Preference<String>): Themes =
        Themes.fromStorage(preference.get())
            ?: Themes.fromStorage(preference.defaultValue())
            ?: Themes.MONET

    private fun resolveDarkTheme(preference: Preference<String>): Themes =
        Themes.resolveDark(stored = preference.get(), fallback = preference.defaultValue())

    private fun persistSideNavExpanded(isExpanded: Boolean) {
        if (preferences.sideNavExpanded().get() != isExpanded) {
            preferences.sideNavExpanded().set(isExpanded)
        }
    }

    private fun trackStartingTab(destination: MainDestination) {
        val stored = preferences.startingTab().get()
        val tracked =
            when {
                stored < 0 -> null
                destination == MainDestination.LIBRARY -> 0
                destination.isRecents -> 1
                else -> null
            } ?: return

        if (stored != tracked) {
            preferences.startingTab().set(tracked)
            mutableState.update { it.reduce(MainEvent.StartingTabChanged(tracked)) }
        }
    }
}
