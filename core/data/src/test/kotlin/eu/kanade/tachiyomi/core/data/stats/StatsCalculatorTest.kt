package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.domain.library.SeriesType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class StatsCalculatorTest {
    private val lookup =
        object : StatsLookup {
            override fun sourceName(sourceId: Long): String? =
                if (sourceId == WEBTOONS) "Webtoons" else "Source $sourceId"

            override fun sourceLanguage(sourceId: Long): String? = if (sourceId == UNKNOWN) null else "en"

            // Tracker 2 scores out of 100, as AniList's point 100.
            override fun tenPointScore(
                syncId: Int,
                score: Double,
            ): Double? = if (syncId == 2) score / 10 else score

            override fun zone(): ZoneId = ZoneOffset.UTC
        }
    private val calculator = StatsCalculator(lookup)

    private val ongoing =
        StatsWork(
            id = 1L,
            title = "Blue Period",
            sourceId = 1L,
            status = 1,
            chapters = 30,
            readChapters = 10,
            readDuration = 600L,
            firstReadAt = millis(2023),
            genres = listOf("Drama", "Art"),
            categories = listOf(StatsCategory(id = 5L, name = "Reading")),
            tracks = listOf(StatsTrack(syncId = 1, score = 8.0), StatsTrack(syncId = 2, score = 60.0)),
        )
    private val completed =
        StatsWork(
            id = 2L,
            title = "Tower",
            sourceId = WEBTOONS,
            status = 2,
            chapters = 1,
            readChapters = 1,
            readDuration = 100L,
            firstReadAt = millis(2021),
            genres = listOf("drama"),
            tracks = listOf(StatsTrack(syncId = 1, score = 9.0)),
        )
    private val untracked = StatsWork(id = 3L, title = "Plain", sourceId = UNKNOWN, status = 1, chapters = 0)
    private val works = listOf(ongoing, completed, untracked)

    @Test
    fun `status groups sum chapters and time and average the work scores on 10 points`() {
        val groups = calculator.groups(works, StatsQuery(stat = StatsStat.STATUS))

        assertEquals(listOf(StatsKey.Status(1), StatsKey.Status(2)), groups.map { it.key })
        assertEquals(
            StatsGroup(
                key = StatsKey.Status(1),
                count = 2,
                meanScore = 7.0,
                chaptersRead = 10,
                totalChapters = 30,
                readDuration = 600L,
            ),
            groups[0],
        )
        assertEquals(9.0, groups[1].meanScore)
    }

    @Test
    fun `each sort orders by its value first, as j2k`() {
        val byScore = calculator.groups(works, StatsQuery(stat = StatsStat.STATUS, sort = StatsSort.MEAN_SCORE_DESC))
        val byProgress = calculator.groups(works, StatsQuery(stat = StatsStat.SOURCE, sort = StatsSort.PROGRESS_DESC))

        assertEquals(StatsKey.Status(2), byScore.first().key)
        assertEquals(listOf(1L, WEBTOONS, UNKNOWN), byProgress.map { (it.key as StatsKey.Source).id })
    }

    @Test
    fun `the series type uses the library's classifier and its source name`() {
        val groups = calculator.groups(works, StatsQuery(stat = StatsStat.SERIES_TYPE))

        assertEquals(
            setOf(StatsKey.Series(SeriesType.MANGA), StatsKey.Series(SeriesType.WEBTOON)),
            groups.map { it.key }.toSet(),
        )
    }

    @Test
    fun `scores list every point and the not rated works, in j2k's order`() {
        val groups = calculator.groups(works, StatsQuery(stat = StatsStat.SCORE))

        assertEquals((1..10).map { StatsKey.Score(it) } + StatsKey.Score(null), groups.map { it.key })
        assertEquals(1, groups.single { it.key == StatsKey.Score(7) }.count)
        assertEquals(1, groups.single { it.key == StatsKey.Score(9) }.count)
        assertEquals(1, groups.last().count)
        assertNull(groups.single { it.key == StatsKey.Score(7) }.meanScore)
    }

    @Test
    fun `lengths put each work in the first range it fits and keep the empty ranges`() {
        val groups = calculator.groups(works, StatsQuery(stat = StatsStat.LENGTH))

        assertEquals(StatsCalculator.LENGTHS.size, groups.size)
        assertEquals(StatsKey.Length(0, 0), groups[0].key)
        assertEquals(StatsKey.Length(201, null), groups.last().key)
        assertEquals(listOf(1, 1, 0, 0, 1, 0, 0, 0), groups.map { it.count })
    }

    @Test
    fun `a work counts once per tracker and the tracker mean is its own scores`() {
        val groups = calculator.groups(works, StatsQuery(stat = StatsStat.TRACKER))
        val byTracker = groups.associateBy { (it.key as StatsKey.Tracker).syncId }

        assertEquals(2, byTracker.getValue(1).count)
        assertEquals(8.5, byTracker.getValue(1).meanScore)
        assertEquals(6.0, byTracker.getValue(2).meanScore)
        assertEquals(1, byTracker.getValue(null).count)
        assertNull(byTracker.getValue(null).meanScore)
    }

    @Test
    fun `tags match without case and categories count the works in none as default`() {
        val tags = calculator.groups(works, StatsQuery(stat = StatsStat.TAG))
        val categories = calculator.groups(works, StatsQuery(stat = StatsStat.CATEGORY))

        assertEquals(StatsKey.Tag("Drama"), tags.first().key)
        assertEquals(2, tags.first().count)
        assertEquals(
            setOf(StatsKey.Category(5L, "Reading"), StatsKey.Category(StatsCategory.DEFAULT_ID, null)),
            categories.map { it.key }.toSet(),
        )
        assertEquals(2, categories.single { it.key == StatsKey.Category(StatsCategory.DEFAULT_ID, null) }.count)
    }

    @Test
    fun `start years come from the first read, in order, with the works not started last`() {
        val groups = calculator.groups(works, StatsQuery(stat = StatsStat.START_YEAR))

        assertEquals(listOf(2021, 2023, null), groups.map { (it.key as StatsKey.StartYear).year })
    }

    @Test
    fun `filters apply except the one of the shown stat`() {
        val completedOnly = StatsFilter(statuses = setOf(2))
        val bySource = calculator.groups(works, StatsQuery(stat = StatsStat.SOURCE, filter = completedOnly))
        val byStatus = calculator.groups(works, StatsQuery(stat = StatsStat.STATUS, filter = completedOnly))
        val reading = StatsFilter(categories = setOf(5L))

        assertEquals(listOf(StatsKey.Source(WEBTOONS)), bySource.map { it.key })
        assertEquals(2, byStatus.size)
        assertEquals(
            listOf(StatsKey.Status(1)),
            calculator.groups(works, StatsQuery(stat = StatsStat.STATUS, filter = reading)).map { it.key },
        )
        assertEquals(
            listOf(StatsKey.Language("en")),
            calculator
                .groups(works, StatsQuery(stat = StatsStat.LANGUAGE, filter = StatsFilter(languages = setOf("en"))))
                .filter { it.key == StatsKey.Language("en") }
                .map { it.key },
        )
    }

    @Test
    fun `the chips offer what the library has`() {
        val options = calculator.options(works)

        assertEquals(listOf(SeriesType.MANGA, SeriesType.WEBTOON), options.seriesTypes)
        assertEquals(listOf(1L, WEBTOONS, UNKNOWN), options.sources)
        assertEquals(listOf(1, 2), options.statuses)
        assertEquals(listOf("en"), options.languages)
        assertEquals(listOf(StatsCategory.DEFAULT_ID, 5L), options.categories.map { it.id })
    }

    @Test
    fun `only the hundred largest tags show`() {
        val many =
            (1..120).map { index ->
                StatsWork(id = index.toLong(), title = "$index", sourceId = 1L, genres = listOf("t$index"))
            }

        assertEquals(StatsCalculator.MAX_TAGS, calculator.groups(many, StatsQuery(stat = StatsStat.TAG)).size)
    }

    private fun millis(year: Int): Long =
        LocalDate
            .of(year, 6, 1)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

    private companion object {
        const val WEBTOONS = 7L
        const val UNKNOWN = 9L
    }
}
