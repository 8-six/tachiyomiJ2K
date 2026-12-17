package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.migration.MigrationSearchOptions

/** J2K's pre-migration sheet and source list: what moves, where to search and how to pick. */
@Immutable
data class MigrationOptions(
    val values: MigrationSettingsValues = MigrationSettingsValues(),
    val sources: List<MigrationSourceRow> = emptyList(),
) {
    /** The picked sources in search order; J2K lists picked sources first, in their saved order. */
    val orderedSources: List<MigrationSourceRow>
        get() {
            val picked = values.sourceIds ?: return sources
            val byId = sources.associateBy { row -> row.id }
            val first = picked.mapNotNull { id -> byId[id] }

            return first + sources.filter { row -> row.id !in picked }
        }
}

fun MigrationOptions.isSelected(id: Long): Boolean = values.sourceIds?.contains(id) ?: true

fun MigrationOptions.search(query: String? = null): MigrationSearchOptions =
    MigrationSearchOptions(
        query = query,
        sourceIds = values.sourceIds,
        isMostChapters = values.isMostChapters,
    )

fun MigrationOptions.reduce(event: MigrationOptionsEvent): MigrationOptions =
    when (event) {
        is MigrationOptionsEvent.FlagToggled -> {
            copy(values = values.copy(flags = event.flag.toggle(values.flags)))
        }

        is MigrationOptionsEvent.SourceToggled -> {
            toggleSource(event.id)
        }

        is MigrationOptionsEvent.MostChaptersSelected -> {
            copy(values = values.copy(isMostChapters = event.isMostChapters))
        }

        is MigrationOptionsEvent.SkipPreMigrationToggled -> {
            copy(values = values.copy(isPreMigrationSkipped = event.isSkipped))
        }
    }

// The last picked source stays picked: a search over no source can never find a destination.
private fun MigrationOptions.toggleSource(id: Long): MigrationOptions {
    val picked = values.sourceIds ?: sources.map { row -> row.id }
    val next = if (id in picked) picked - id else picked + id

    return if (next.isEmpty()) this else copy(values = values.copy(sourceIds = next))
}
