package eu.kanade.tachiyomi.feature.browse.state

import dev.zacsweers.metro.Inject

/** Builds the settings ViewModel of the source a route names. */
@Inject
class SourceSettingsViewModelFactory(
    private val repository: SourceSettingsRepository,
) {
    fun create(sourceId: Long): SourceSettingsViewModel =
        SourceSettingsViewModel(sourceId = sourceId, repository = repository)
}
