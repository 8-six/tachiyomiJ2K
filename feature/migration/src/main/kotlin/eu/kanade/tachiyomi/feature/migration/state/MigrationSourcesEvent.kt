package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder

sealed interface MigrationSourcesEvent {
    data class SourceClicked(
        val sourceId: Long,
    ) : MigrationSourcesEvent

    data object SourceClosed : MigrationSourcesEvent

    data class OrderSelected(
        val order: MigrationSourceOrder,
    ) : MigrationSourcesEvent
}
