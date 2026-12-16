package eu.kanade.tachiyomi.feature.settings

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel

@ContributesTo(AppScope::class)
interface SettingsGraph {
    val settingsViewModel: SettingsViewModel
}
