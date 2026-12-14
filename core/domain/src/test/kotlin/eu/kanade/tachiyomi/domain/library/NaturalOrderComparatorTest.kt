package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NaturalOrderComparatorTest {
    @Test
    fun `chapter numbers compare by value`() {
        val sorted = listOf("Capítulo 10", "Capítulo 2", "Capítulo 1").sortedWith(NaturalOrderComparator)

        assertEquals(listOf("Capítulo 1", "Capítulo 2", "Capítulo 10"), sorted)
    }

    @Test
    fun `case and accents do not change the order`() {
        val sorted = listOf("Zebra", "árvore", "Éclair").sortedWith(NaturalOrderComparator)

        assertEquals(listOf("árvore", "Éclair", "Zebra"), sorted)
    }

    @Test
    fun `equal after folding keeps the input order`() {
        val sorted = listOf("eclair", "Éclair", "beta").sortedWith(NaturalOrderComparator)

        assertEquals(listOf("beta", "eclair", "Éclair"), sorted)
        assertEquals(0, NaturalOrderComparator.compare(first = "Éclair", second = "eclair"))
    }

    @Test
    fun `leading zeros compare by numeric value`() {
        val sorted = listOf("p010", "p002", "p1").sortedWith(NaturalOrderComparator)

        assertEquals(listOf("p1", "p002", "p010"), sorted)
    }

    @Test
    fun `a prefix sorts before the longer text`() {
        assertTrue(NaturalOrderComparator.compare(first = "cap", second = "capítulo") < 0)
    }

    @Test
    fun `digits sort before punctuation`() {
        assertTrue(NaturalOrderComparator.compare(first = "Ch1", second = "Ch.1") < 0)
    }

    @Test
    fun `huge digit runs do not overflow`() {
        assertEquals(
            -1,
            NaturalOrderComparator.compare(
                first = "p99999999999999999999999",
                second = "p100000000000000000000000",
            ),
        )
    }

    @Test
    fun `equal strings compare as zero`() {
        assertEquals(0, NaturalOrderComparator.compare(first = "", second = ""))
        assertEquals(0, NaturalOrderComparator.compare(first = "Capítulo 2", second = "Capítulo 2"))
    }
}
