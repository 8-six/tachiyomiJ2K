package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.domain.library.SeriesType

/**
 * J2K's `StatsDetailsPresenter` as pure functions: the library grouped by one stat, after the filters of the other
 * stats, with the mean tracker score on 10 points, chapters read and time read of each group.
 */
class StatsCalculator(
    lookup: StatsLookup,
) {
    private val facts = StatsWorkFacts(lookup)
    private val grouping = StatsGrouping(facts)

    fun groups(
        works: List<StatsWork>,
        query: StatsQuery,
    ): List<StatsGroup> {
        val groups = grouping.byStat(works = filter(works = works, query = query), stat = query.stat)
        val sorted = if (query.stat.isSortable) groups.sortedWith(comparator(query.sort)) else groups

        return if (query.stat == StatsStat.TAG) sorted.take(MAX_TAGS) else sorted
    }

    /** The values the filter chips offer, in a stable order. */
    fun options(works: List<StatsWork>): StatsOptions =
        StatsOptions(
            seriesTypes = SeriesType.entries.filter { type -> works.any { work -> facts.seriesType(work) == type } },
            sources =
                works
                    .asSequence()
                    .map { work -> work.sourceId }
                    .distinct()
                    .sorted()
                    .toList(),
            statuses =
                works
                    .asSequence()
                    .map { work -> work.status }
                    .distinct()
                    .sorted()
                    .toList(),
            languages =
                works
                    .asSequence()
                    .mapNotNull(facts::language)
                    .distinct()
                    .sorted()
                    .toList(),
            categories =
                works
                    .asSequence()
                    .flatMap { work -> work.categories.ifEmpty { listOf(DEFAULT_CATEGORY) } }
                    .distinctBy { category -> category.id }
                    .sortedBy { category -> category.id }
                    .toList(),
        )

    // As J2K, the chip of the shown stat doesn't filter it.
    private fun filter(
        works: List<StatsWork>,
        query: StatsQuery,
    ): List<StatsWork> {
        val filter = query.filter
        val stat = query.stat

        return works.filter { work ->
            matches(filter.seriesTypes, facts.seriesType(work), isSkipped = stat == StatsStat.SERIES_TYPE) &&
                matches(filter.statuses, work.status, isSkipped = stat == StatsStat.STATUS) &&
                matches(filter.sources, work.sourceId, isSkipped = stat == StatsStat.SOURCE) &&
                matches(filter.languages, facts.language(work), isSkipped = stat == StatsStat.LANGUAGE) &&
                (
                    stat == StatsStat.CATEGORY ||
                        filter.categories.isEmpty() ||
                        facts.categoryIds(work).any { id -> id in filter.categories }
                )
        }
    }

    private fun <T> matches(
        selected: Set<T>,
        value: T?,
        isSkipped: Boolean,
    ): Boolean = isSkipped || selected.isEmpty() || value in selected

    private fun comparator(sort: StatsSort): Comparator<StatsGroup> {
        val byCount = compareByDescending<StatsGroup> { group -> group.count }
        val byProgress = compareByDescending<StatsGroup> { group -> group.chaptersRead }
        val byScore = compareByDescending<StatsGroup> { group -> group.meanScore ?: NO_SCORE }

        return when (sort) {
            StatsSort.COUNT_DESC -> byCount.then(byProgress).then(byScore)
            StatsSort.PROGRESS_DESC -> byProgress.then(byCount).then(byScore)
            StatsSort.MEAN_SCORE_DESC -> byScore.then(byCount).then(byProgress)
        }
    }

    companion object {
        /** J2K shows the 100 largest tags. */
        const val MAX_TAGS = 100

        /** J2K's chapter count ranges. */
        val LENGTHS: List<IntRange> = listOf(0..0, 1..1, 2..10, 11..25, 26..50, 51..100, 101..200, 201..Int.MAX_VALUE)

        internal val DEFAULT_CATEGORY = StatsCategory(id = StatsCategory.DEFAULT_ID, name = "")
        private const val NO_SCORE = -1.0
    }
}
