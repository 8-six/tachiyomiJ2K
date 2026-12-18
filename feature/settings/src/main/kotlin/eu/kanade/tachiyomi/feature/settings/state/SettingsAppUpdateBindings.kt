package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** The app update preferences of the General page, which [SettingsPreferenceBindings] binds itself. */
internal class SettingsAppUpdateBindings(
    preferences: Preferences,
) {
    private val autoUpdate = preferences.appShouldAutoUpdate()
    private val nightly = preferences.checkForNightly()
    private val beta = preferences.checkForBetas()

    val bound: List<Preference<*>> = listOf(autoUpdate, nightly, beta)

    fun load(): SettingsAppUpdateState =
        SettingsAppUpdateState(
            autoUpdate = autoUpdate.get(),
            isNightlyChecked = nightly.get(),
            isBetaChecked = beta.get(),
        )

    fun persist(event: SettingsEvent.AppUpdate) {
        when (event) {
            is SettingsEvent.AppAutoUpdateChanged -> autoUpdate.set(event.value)
            is SettingsEvent.NightlyChanged -> nightly.set(event.isEnabled)
            is SettingsEvent.BetaChanged -> beta.set(event.isEnabled)
            SettingsEvent.BetaWarningRequested, SettingsEvent.BetaWarningDismissed -> Unit
        }
    }
}
