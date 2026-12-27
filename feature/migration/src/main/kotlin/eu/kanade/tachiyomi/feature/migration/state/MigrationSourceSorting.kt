package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder

/** J2K's `BaseMigrationPresenter.findSourcesWithManga`: one group per source, in the order of [sortSources]. */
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

/**
 * The sources that are gone or orphaned come first, so the works that most need a move are on top. J2K did that only in
 * its "Obsolete" order, which is a stored value of the setting still and now sorts by name.
 */
internal fun sortSources(
    groups: List<MigrationSourceGroup>,
    order: MigrationSourceOrder,
): List<MigrationSourceGroup> {
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, MigrationSourceGroup::displayName)
    val byOrder =
        when (order) {
            MigrationSourceOrder.MostEntries -> compareByDescending { group -> group.works.size }
            MigrationSourceOrder.Alphabetically, MigrationSourceOrder.Obsolete -> byName
        }

    return groups.sortedWith(compareByDescending(MigrationSourceGroup::isStale).then(byOrder).then(byName))
}
