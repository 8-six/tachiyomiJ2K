package eu.kanade.tachiyomi.util.chapter

import eu.kanade.tachiyomi.data.database.models.ChapterImpl
import eu.kanade.tachiyomi.util.chapter.ChapterFilter.Companion.smartMerged
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanlatorCoverageTest {
    private fun chapter(
        number: Float,
        group: String,
        order: Int,
    ) = ChapterImpl().apply {
        url = "/$group/$number"
        chapter_number = number
        scanlator = group
        source_order = order
    }

    @Test
    fun `ranges collapse whole numbers and keep decimals apart`() {
        assertEquals("1–3, 5, 7.5, 9–10", ScanlatorCoverage.ranges(listOf(3f, 1f, 2f, 5f, 7.5f, 9f, 10f)))
        assertEquals("", ScanlatorCoverage.ranges(emptyList()))
    }

    @Test
    fun `unranked groups follow the priority by coverage`() {
        val order = ScanlatorCoverage.order(listOf("Small", "Big", "Ranked"), listOf("Ranked", "Gone"), mapOf("Small" to 1, "Big" to 9))
        assertEquals(listOf("Ranked", "Big", "Small"), order)
    }

    @Test
    fun `without a priority the most complete group wins duplicates`() {
        // B is later in the source list but covers more of the series
        val list = listOf(chapter(1f, "A", 0), chapter(1f, "B", 1), chapter(2f, "B", 2), chapter(3f, "B", 3))
        assertEquals(listOf("/B/1.0", "/B/2.0", "/B/3.0"), list.smartMerged(emptyList()).map { it.url })
    }

    @Test
    fun `groups that split the work both keep their chapters`() {
        val list = listOf(chapter(1f, "A", 0), chapter(2f, "A", 1), chapter(3f, "B", 2), chapter(4f, "B", 3))
        assertEquals(4, list.smartMerged(listOf("A")).size)
    }
}
