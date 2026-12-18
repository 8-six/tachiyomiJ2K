package eu.kanade.tachiyomi.core.data.stats

import kotlin.math.roundToInt

/** The groups of each stat, before sorting; J2K's `setup*` functions. */
internal class StatsGrouping(
    private val facts: StatsWorkFacts,
) {
    fun byStat(
        works: List<StatsWork>,
        stat: StatsStat,
    ): List<StatsGroup> =
        when (stat) {
            StatsStat.SERIES_TYPE -> grouped(works) { work -> listOf(StatsKey.Series(facts.seriesType(work))) }
            StatsStat.STATUS -> grouped(works) { work -> listOf(StatsKey.Status(work.status)) }
            StatsStat.SCORE -> scores(works)
            StatsStat.LENGTH -> lengths(works)
            StatsStat.LANGUAGE -> grouped(works) { work -> listOf(StatsKey.Language(facts.language(work))) }
            StatsStat.SOURCE -> grouped(works) { work -> listOf(StatsKey.Source(work.sourceId)) }
            StatsStat.TRACKER -> trackers(works)
            StatsStat.CATEGORY -> grouped(works, ::categoryKeys)
            StatsStat.TAG -> tags(works)
            StatsStat.START_YEAR -> startYears(works)
            StatsStat.READ_DURATION -> emptyList()
        }

    private fun grouped(
        works: List<StatsWork>,
        keysOf: (StatsWork) -> List<StatsKey>,
    ): List<StatsGroup> {
        val byKey = linkedMapOf<StatsKey, MutableList<StatsWork>>()

        works.forEach { work -> keysOf(work).forEach { key -> byKey.getOrPut(key) { mutableListOf() } += work } }

        return byKey.map { (key, members) -> group(key = key, works = members) }
    }

    private fun group(
        key: StatsKey,
        works: List<StatsWork>,
        meanScore: Double? = facts.meanScore(works),
    ): StatsGroup =
        StatsGroup(
            key = key,
            count = works.size,
            meanScore = meanScore,
            chaptersRead = works.sumOf { work -> work.readChapters },
            totalChapters = works.sumOf { work -> work.chapters },
            readDuration = works.sumOf { work -> work.readDuration },
        )

    // J2K lists every score from 1 to 10, then the works not rated, empty ones included.
    private fun scores(works: List<StatsWork>): List<StatsGroup> {
        val byScore =
            works.groupBy { work -> facts.workScore(work)?.let(::scoreKey) }

        return ((MIN_SCORE..MAX_SCORE).toList() + listOf(null)).map { score ->
            group(key = StatsKey.Score(score), works = byScore[score].orEmpty(), meanScore = score?.toDouble())
        }
    }

    // Each work counts in the range its chapter count fits, every range shown.
    private fun lengths(works: List<StatsWork>): List<StatsGroup> =
        StatsCalculator.LENGTHS.map { range ->
            val last = range.last.takeIf { value -> value != Int.MAX_VALUE }

            group(key = StatsKey.Length(range.first, last), works = works.filter { work -> work.chapters in range })
        }

    // A work counts once for each tracker it is on; the tracker's mean is its own scores only.
    private fun trackers(works: List<StatsWork>): List<StatsGroup> {
        val pairs = works.flatMap { work -> work.tracks.ifEmpty { listOf(null) }.map { track -> work to track } }

        return pairs.groupBy { (_, track) -> track?.syncId }.map { (syncId, members) ->
            val scores = members.mapNotNull { (_, track) -> track?.let(facts::trackScore) }

            group(
                key = StatsKey.Tracker(syncId),
                works = members.map { (work, _) -> work },
                meanScore = averageOrNull(scores)?.let(::roundToTwoDecimals),
            )
        }
    }

    // Tags match without case, named as first seen, as J2K.
    private fun tags(works: List<StatsWork>): List<StatsGroup> {
        val names = works.flatMap { work -> work.genres }.distinctBy { tag -> tag.uppercase() }

        return names.map { tag ->
            group(
                key = StatsKey.Tag(tag),
                works = works.filter { work -> work.genres.any { genre -> genre.equals(tag, ignoreCase = true) } },
            )
        }
    }

    private fun startYears(works: List<StatsWork>): List<StatsGroup> =
        grouped(works) { work -> listOf(StatsKey.StartYear(facts.startYear(work))) }
            .sortedWith(compareBy(nullsLast()) { group -> (group.key as StatsKey.StartYear).year })

    private fun categoryKeys(work: StatsWork): List<StatsKey> =
        work.categories.ifEmpty { listOf(StatsCalculator.DEFAULT_CATEGORY) }.map { category ->
            StatsKey.Category(id = category.id, name = category.name.takeIf { category.id != StatsCategory.DEFAULT_ID })
        }

    private fun scoreKey(score: Double): Int =
        score.roundToInt().coerceIn(minimumValue = MIN_SCORE, maximumValue = MAX_SCORE)

    private companion object {
        const val MIN_SCORE = 1
        const val MAX_SCORE = 10
    }
}
