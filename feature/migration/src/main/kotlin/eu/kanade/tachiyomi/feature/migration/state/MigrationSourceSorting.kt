package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder

/** J2K's `BaseMigrationPresenter.findSourcesWithManga`: one group per source, sorted by the chosen order. */
internal fun groupBySource(
    works: List<MigrationLibraryWork>,
    order: MigrationSourceOrder,
): List<MigrationSourceGroup> {
    val groups =
        works.groupBy { work -> work.key.sourceId }.map { (sourceId, sourceWorks) ->
            val first = sourceWorks.first()

            MigrationSourceGroup(
                sourceId = sourceId,
                name = first.sourceName,
                savedName = first.savedSourceName,
                language = first.sourceLanguage,
                works = sourceWorks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, MigrationLibraryWork::title)),
                isObsolete = first.isSourceObsolete,
            )
        }

    return sortSources(groups, order)
}

internal fun sortSources(
    groups: List<MigrationSourceGroup>,
    order: MigrationSourceOrder,
): List<MigrationSourceGroup> {
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, MigrationSourceGroup::displayName)
    val comparator =
        when (order) {
            MigrationSourceOrder.Alphabetically -> byName

            MigrationSourceOrder.MostEntries -> compareByDescending<MigrationSourceGroup> { group -> group.works.size }

            // Sources that are gone or orphaned come first, so the works that most need a move are on top.
            MigrationSourceOrder.Obsolete -> compareByDescending(MigrationSourceGroup::isStale)
        }

    return groups.sortedWith(comparator.then(byName))
}
