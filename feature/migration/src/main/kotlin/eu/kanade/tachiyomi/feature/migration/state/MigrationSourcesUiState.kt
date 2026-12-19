package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder

/**
 * J2K's migration tab: the sources with library works, or the works of [selectedSourceId]. [icons] are the
 * source icon URLs by source id.
 */
@Immutable
data class MigrationSourcesUiState(
    val isLoading: Boolean = true,
    val sources: List<MigrationSourceGroup> = emptyList(),
    val order: MigrationSourceOrder = MigrationSourceOrder.Alphabetically,
    val selectedSourceId: Long? = null,
    val icons: Map<Long, String> = emptyMap(),
) {
    val selectedSource: MigrationSourceGroup?
        get() = selectedSourceId?.let { id -> sources.firstOrNull { group -> group.sourceId == id } }
}
