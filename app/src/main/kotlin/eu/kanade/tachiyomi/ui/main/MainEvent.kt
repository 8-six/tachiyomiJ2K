package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues

sealed interface MainEvent {
    sealed interface Navigation : MainEvent

    sealed interface Preferences : MainEvent

    sealed interface Appearance : MainEvent

    data class DestinationShown(
        val destination: MainDestination?,
    ) : Navigation

    data class BottomNavVisibilityChanged(
        val isVisible: Boolean,
    ) : Navigation

    /** A view picked on the Recents page, which J2K opens again the next time. */
    data class RecentsViewPicked(
        val destination: MainDestination,
    ) : Preferences

    data class ExtensionUpdatesChanged(
        val count: Int,
    ) : Preferences

    data class StartingTabChanged(
        val value: Int,
    ) : Preferences

    data class BackToStartChanged(
        val isEnabled: Boolean,
    ) : Preferences

    data class NavLabelsChanged(
        val value: Int,
    ) : Preferences

    data class NovelsTabChanged(
        val value: Int,
    ) : Preferences

    data class NovelAvailabilityChanged(
        val isAvailable: Boolean?,
    ) : Preferences

    data class HideBottomNavOnScrollChanged(
        val isEnabled: Boolean,
    ) : Preferences

    data class SideNavModeChanged(
        val mode: PreferenceValues.SideNavMode,
    ) : Preferences

    data class SideNavIconAlignmentChanged(
        val alignment: Int,
    ) : Preferences

    data class SideNavExpandedChanged(
        val isExpanded: Boolean,
    ) : Preferences

    data class AppLanguageChanged(
        val language: AppLanguage,
    ) : Appearance

    data class ThemeChanged(
        val theme: MainThemeState,
    ) : Appearance
}
