package eu.kanade.tachiyomi.ui.main

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues

@Immutable
data class MainUiState(
    val startingTab: Int = 0,
    /** The Recents view picked last, which the single Recents item opens. */
    val recentsView: MainDestination = MainDestination.RECENTS_GROUPED,
    val isBackToStart: Boolean = true,
    val novelsTab: Int = PreferenceValues.NOVELS_TAB_AUTO,
    val isNovelAvailable: Boolean? = null,
    val isBottomNavAutoHideEnabled: Boolean = true,
    val isBottomNavVisible: Boolean = true,
    /** J2K's `ui_nav_labels`: 0 always, 1 selected only, 2 never. */
    val navLabels: Int = 0,
    val sideNavMode: PreferenceValues.SideNavMode = PreferenceValues.SideNavMode.DEFAULT,
    val sideNavIconAlignment: Int = 1,
    val isSideNavExpanded: Boolean = true,
    val badges: MainBadges = MainBadges(),
    val isIncognito: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val theme: MainThemeState = MainThemeState(),
) {
    val isNovelTabVisible: Boolean
        get() = novelsTabVisible(mode = novelsTab, availability = isNovelAvailable)
}

val MainUiState.startDestination: MainDestination
    get() = resolveRecents(destination = startDestinationFor(startingTab), current = null)

/** Recents asked for as a whole: the view on screen, else the one picked last. Other destinations stay as they are. */
fun MainUiState.resolveRecents(
    destination: MainDestination,
    current: MainDestination?,
): MainDestination =
    if (destination == MainDestination.RECENTS_GROUPED) {
        current?.takeIf { shown -> shown.isRecents } ?: recentsView
    } else {
        destination
    }

fun MainUiState.resolveRecents(
    request: MainRequest,
    current: MainDestination?,
): MainRequest = request.copy(destination = resolveRecents(destination = request.destination, current = current))

fun MainUiState.backDecision(current: MainDestination): MainBackDecision =
    when {
        // As in J2K, a view opened over the picked one goes back to it first.
        current.isRecents && current != recentsView -> MainBackDecision.GoTo(recentsView)

        isBackToStart && current != startDestination -> MainBackDecision.GoTo(startDestination)

        else -> MainBackDecision.Exit
    }

fun novelsTabVisible(
    mode: Int,
    availability: Boolean?,
): Boolean =
    when (mode) {
        PreferenceValues.NOVELS_TAB_ALWAYS -> true
        PreferenceValues.NOVELS_TAB_NEVER -> false
        else -> availability == true
    }

fun novelsTabDefinitivelyHidden(
    mode: Int,
    availability: Boolean?,
): Boolean =
    when (mode) {
        PreferenceValues.NOVELS_TAB_ALWAYS -> false
        PreferenceValues.NOVELS_TAB_NEVER -> true
        else -> availability == false
    }

fun MainUiState.reduce(event: MainEvent): MainUiState =
    when (event) {
        is MainEvent.Navigation -> reduceNavigation(event)
        is MainEvent.Preferences -> reducePreferences(event)
        is MainEvent.Appearance -> reduceAppearance(event)
    }

private fun MainUiState.reduceNavigation(event: MainEvent.Navigation): MainUiState =
    when (event) {
        is MainEvent.DestinationShown -> {
            copy(isBottomNavVisible = true)
        }

        is MainEvent.BottomNavVisibilityChanged -> {
            copy(isBottomNavVisible = !isBottomNavAutoHideEnabled || event.isVisible)
        }
    }

private fun MainUiState.reducePreferences(event: MainEvent.Preferences): MainUiState =
    when (event) {
        is MainEvent.RecentsViewPicked -> {
            copy(recentsView = event.destination)
        }

        is MainEvent.IncognitoChanged -> {
            copy(isIncognito = event.isIncognito)
        }

        is MainEvent.BadgesChanged -> {
            copy(badges = event.badges)
        }

        is MainEvent.StartingTabChanged -> {
            copy(startingTab = event.value)
        }

        is MainEvent.BackToStartChanged -> {
            copy(isBackToStart = event.isEnabled)
        }

        is MainEvent.NavLabelsChanged -> {
            copy(navLabels = event.value)
        }

        is MainEvent.NovelsTabChanged -> {
            copy(novelsTab = event.value)
        }

        is MainEvent.NovelAvailabilityChanged -> {
            copy(isNovelAvailable = event.isAvailable)
        }

        is MainEvent.HideBottomNavOnScrollChanged -> {
            copy(
                isBottomNavAutoHideEnabled = event.isEnabled,
                isBottomNavVisible = !event.isEnabled || isBottomNavVisible,
            )
        }

        is MainEvent.SideNavModeChanged -> {
            copy(sideNavMode = event.mode)
        }

        is MainEvent.SideNavIconAlignmentChanged -> {
            copy(sideNavIconAlignment = event.alignment)
        }

        is MainEvent.SideNavExpandedChanged -> {
            copy(isSideNavExpanded = event.isExpanded)
        }
    }

private fun MainUiState.reduceAppearance(event: MainEvent.Appearance): MainUiState =
    when (event) {
        is MainEvent.AppLanguageChanged -> {
            copy(appLanguage = event.language)
        }

        is MainEvent.ThemeChanged -> {
            copy(theme = event.theme)
        }
    }
