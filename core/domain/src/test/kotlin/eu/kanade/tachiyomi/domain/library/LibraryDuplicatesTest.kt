package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryDuplicatesTest {
    @Test
    fun `titles that differ only in case and spaces form one group`() {
        val first = entry(workKey("a", sourceId = 2L), "One  Piece ")
        val second = entry(workKey("b", sourceId = 1L), "one piece")
        val other = entry(workKey("c"), "Berserk")

        val groups = LibraryDuplicates.group(listOf(first, other, second))

        assertEquals(listOf(listOf(second, first)), groups)
    }

    @Test
    fun `a work listed once per category is not its own duplicate`() {
        val work = entry(workKey("a"), "Berserk")

        assertTrue(LibraryDuplicates.group(listOf(work, work.copy(categoryPosition = 1))).isEmpty())
    }

    @Test
    fun `manga and novels with the same title stay apart and blank titles are ignored`() {
        val manga = entry(workKey("a"), "Solo Leveling")
        val novel = entry(workKey("b"), "Solo Leveling", kind = MediaKind.NOVEL)
        val blankOne = entry(workKey("c"), " ")
        val blankTwo = entry(workKey("d"), "")

        assertTrue(LibraryDuplicates.group(listOf(manga, novel, blankOne, blankTwo)).isEmpty())
    }

    @Test
    fun `bigger groups come first, then groups by title`() {
        val zetaA = entry(workKey("z1"), "Zeta")
        val zetaB = entry(workKey("z2"), "Zeta")
        val zetaC = entry(workKey("z3"), "Zeta")
        val alphaA = entry(workKey("a1"), "Alpha")
        val alphaB = entry(workKey("a2"), "alpha")
        val betaA = entry(workKey("b1"), "Beta")
        val betaB = entry(workKey("b2"), "Beta")

        val groups = LibraryDuplicates.group(listOf(betaA, alphaA, zetaA, betaB, zetaB, alphaB, zetaC))

        assertEquals(listOf("Zeta", "Alpha", "Beta"), groups.map { group -> group.first().title })
    }
}
