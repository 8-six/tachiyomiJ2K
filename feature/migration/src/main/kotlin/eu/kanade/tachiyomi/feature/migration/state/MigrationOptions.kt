package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.migration.MigrationSearchOptions

/**
 * J2K's pre-migration sheet and source list: what moves, where to search and how to pick. [extraSearch] holds for
 * one migration only, as J2K does not store it.
 */
@Immutable
data class MigrationOptions(
    val values: MigrationSettingsValues = MigrationSettingsValues(),
    val sources: List<MigrationSourceRow> = emptyList(),
    val browse: MigrationBrowseChoices = MigrationBrowseChoices(),
    val extraSearch: String = "",
) {
    /** The picked sources in search order; without a saved pick, the ones Browse does not hide. */
    val pickedIds: List<Long>
        get() = values.sourceIds ?: sources.map { row -> row.id }.filter { id -> id !in browse.hiddenIds }

    /** The picked sources in search order; J2K lists picked sources first, in their saved order. */
    val orderedSources: List<MigrationSourceRow>
        get() {
            val picked = pickedIds
            val byId = sources.associateBy { row -> row.id }

            return picked.mapNotNull { id -> byId[id] } + sources.filter { row -> row.id !in picked }
        }

    /** A search over no picked source can never find a destination. */
    val isStartAvailable: Boolean
        get() = sources.isEmpty() || pickedIds.isNotEmpty()
}

/**
 * The options as the screen opens: J2K lists the sources in the enabled languages by language and name. A saved pick
 * only counts for sources that are still listed, since a restored backup names sources that are not installed.
 */
internal fun migrationOptions(
    values: MigrationSettingsValues,
    sources: List<MigrationSourceRow>,
    browse: MigrationBrowseChoices,
): MigrationOptions {
    val languages = browse.enabledLanguages
    val enabled = sources.filter { row -> languages == null || row.language in languages }
    val listed = enabled.ifEmpty { sources }.sortedBy { row -> "(${row.language}) ${row.name}" }

    val ids = listed.mapTo(mutableSetOf()) { row -> row.id }
    val picked = values.sourceIds.orEmpty().filter { id -> id in ids }

    return MigrationOptions(
        values = values.copy(sourceIds = picked.ifEmpty { null }),
        sources = listed,
        browse = browse,
    )
}

fun MigrationOptions.isSelected(id: Long): Boolean = id in pickedIds

fun MigrationOptions.search(query: String? = null): MigrationSearchOptions =
    MigrationSearchOptions(
        query = query,
        sourceIds = pickedIds,
        isMostChapters = values.isMostChapters,
        extraSearchParams = extraSearch.ifBlank { null },
    )

fun MigrationOptions.reduce(event: MigrationOptionsEvent): MigrationOptions =
    when (event) {
        is MigrationOptionsEvent.FlagToggled -> {
            copy(values = values.copy(flags = event.flag.toggle(values.flags)))
        }

        is MigrationOptionsEvent.SourceToggled -> {
            val picked = pickedIds

            withPicked(if (event.id in picked) picked - event.id else picked + event.id)
        }

        is MigrationOptionsEvent.SourcesMatched -> {
            withPicked(matching(event.match))
        }

        is MigrationOptionsEvent.MostChaptersSelected -> {
            copy(values = values.copy(isMostChapters = event.isMostChapters))
        }

        is MigrationOptionsEvent.SkipPreMigrationToggled -> {
            copy(values = values.copy(isPreMigrationSkipped = event.isSkipped))
        }

        is MigrationOptionsEvent.ExtraSearchChanged -> {
            copy(extraSearch = event.text)
        }
    }

private fun MigrationOptions.withPicked(ids: List<Long>): MigrationOptions = copy(values = values.copy(sourceIds = ids))

// "Select all" keeps the shown order; the two matches start over by language and name.
private fun MigrationOptions.matching(match: MigrationSourceMatch): List<Long> =
    when (match) {
        MigrationSourceMatch.NONE -> emptyList()
        MigrationSourceMatch.ALL -> orderedSources.map { row -> row.id }
        MigrationSourceMatch.ENABLED -> sources.map { row -> row.id }.filter { id -> id !in browse.hiddenIds }
        MigrationSourceMatch.PINNED -> sources.map { row -> row.id }.filter { id -> id in browse.pinnedIds }
    }
