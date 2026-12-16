package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScanlatorCoverageTest {
    @Test
    fun `numbers by scanlator counts each group on multi group chapters`() {
        val chapters =
            listOf(
                chapter("1", chapterNumber = 1.0, scanlator = "A"),
                chapter("2", chapterNumber = 2.0, scanlator = "A & B"),
                chapter("3", chapterNumber = 3.0, scanlator = "B & B"),
                chapter("4", chapterNumber = -1.0, scanlator = "A"),
                chapter("5", chapterNumber = null, scanlator = "A"),
            )

        assertEquals(
            mapOf("A" to setOf(1.0, 2.0), "B" to setOf(2.0, 3.0)),
            ScanlatorCoverage.numbersByScanlator(chapters),
        )
        assertEquals(
            ScanlatorStats(name = "A", count = 2, ranges = "1\u20132"),
            ScanlatorCoverage.stats(chapters)["A"],
        )
    }

    @Test
    fun `order ranks priority groups first then coverage count then lowercase name`() {
        val order =
            ScanlatorCoverage.order(
                scanlators = listOf("Zeta", "beta", "Alpha", "Gamma"),
                priority = listOf("Gamma", "Missing"),
                counts = mapOf("Zeta" to 1, "beta" to 3, "Alpha" to 3, "Gamma" to 1),
            )

        assertEquals(listOf("Gamma", "Alpha", "beta", "Zeta"), order)
    }

    @Test
    fun `ranges collapse consecutive whole chapter numbers and keep decimals alone`() {
        assertEquals("", ScanlatorCoverage.ranges(emptySet()))
        assertEquals("1\u20133, 10.5, 20\u201321", ScanlatorCoverage.ranges(setOf(1.0, 2.0, 3.0, 10.5, 20.0, 21.0)))
        assertEquals("1, 1.5, 2", ScanlatorCoverage.ranges(setOf(1.0, 1.5, 2.0)))
    }
}
