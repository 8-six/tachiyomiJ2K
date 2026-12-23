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

    /** The reader picked a Recents view; one opened by a shortcut or a notification is not kept. */
    data class RecentsViewPicked(
        val destination: MainDestination,
    ) : Preferences

    data class IncognitoChanged(
        val isIncognito: Boolean,
    ) : Preferences

    data class BadgesChanged(
        val badges: MainBadges,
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
