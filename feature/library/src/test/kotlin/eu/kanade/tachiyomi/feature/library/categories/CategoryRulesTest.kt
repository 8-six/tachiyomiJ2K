package eu.kanade.tachiyomi.feature.library.categories

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CategoryRulesTest {
    @Test
    fun `download box hides only while new chapters download for every category`() {
        assertEquals(CategoryFlag.DEFAULT, CategoryRules().flagsFor(1L).download)
        assertNull(CategoryRules(isDownloadingNew = true).flagsFor(1L).download)
        assertEquals(
            CategoryFlag.INCLUDED,
            CategoryRules(isDownloadingNew = true, downloadIncluded = setOf(1L)).flagsFor(1L).download,
        )
        assertEquals(
            CategoryFlag.DEFAULT,
            CategoryRules(isDownloadingNew = false, downloadIncluded = setOf(1L)).flagsFor(1L).download,
        )
    }

    @Test
    fun `update box shows while automatic updates run for some categories`() {
        assertNull(CategoryRules(updateIncluded = setOf(1L)).flagsFor(1L).update)
        assertNull(CategoryRules(updateInterval = 12).flagsFor(1L).update)
        assertEquals(
            CategoryFlag.EXCLUDED,
            CategoryRules(updateInterval = 12, updateExcluded = setOf(1L)).flagsFor(1L).update,
        )
        assertEquals(
            CategoryFlag.DEFAULT,
            CategoryRules(updateInterval = 12, updateIncluded = setOf(2L)).flagsFor(null).update,
        )
    }

    @Test
    fun `a box moves through not set, included and excluded`() {
        assertEquals(CategoryFlag.INCLUDED, CategoryFlag.DEFAULT.next())
        assertEquals(CategoryFlag.EXCLUDED, CategoryFlag.INCLUDED.next())
        assertEquals(CategoryFlag.DEFAULT, CategoryFlag.EXCLUDED.next())
    }

    @Test
    fun `including a category turns download new chapters on and dropping the last turns it off`() {
        val before = CategoryFlags(download = CategoryFlag.DEFAULT)
        val included =
            CategoryRules().applied(id = 1L, before = before, after = CategoryFlags(download = CategoryFlag.INCLUDED))

        assertTrue(included.isDownloadingNew)
        assertEquals(setOf(1L), included.downloadIncluded)

        val dropped =
            included
                .applied(
                    id = 1L,
                    before = CategoryFlags(download = CategoryFlag.INCLUDED),
                    after = CategoryFlags(CategoryFlag.EXCLUDED),
                )

        assertFalse(dropped.isDownloadingNew)
        assertEquals(emptySet<Long>(), dropped.downloadIncluded)
        assertEquals(setOf(1L), dropped.downloadExcluded)
    }

    @Test
    fun `excluding while downloads are off leaves them off`() {
        val rules = CategoryRules(downloadIncluded = setOf(2L))
        val after =
            rules
                .applied(
                    id = 1L,
                    before = CategoryFlags(CategoryFlag.DEFAULT),
                    after = CategoryFlags(CategoryFlag.EXCLUDED),
                )

        assertFalse(after.isDownloadingNew)
        assertEquals(setOf(1L), after.downloadExcluded)
    }

    @Test
    fun `dropping the last included category stops automatic updates`() {
        val rules = CategoryRules(updateInterval = 12, updateIncluded = setOf(1L))
        val excluded =
            rules
                .applied(
                    id = 1L,
                    before = CategoryFlags(update = CategoryFlag.INCLUDED),
                    after = CategoryFlags(update = CategoryFlag.DEFAULT),
                )
        val onlyExcluded =
            CategoryRules(updateInterval = 12, updateExcluded = setOf(2L))
                .applied(
                    id = 1L,
                    before = CategoryFlags(update = CategoryFlag.DEFAULT),
                    after = CategoryFlags(update = CategoryFlag.EXCLUDED),
                )

        assertEquals(0, excluded.updateInterval)
        assertEquals(12, onlyExcluded.updateInterval)
        assertEquals(setOf(1L, 2L), onlyExcluded.updateExcluded)
    }

    @Test
    fun `an unchanged box writes nothing`() {
        val rules = CategoryRules(isDownloadingNew = true, downloadIncluded = setOf(2L))
        val flags = CategoryFlags(download = CategoryFlag.DEFAULT)

        assertEquals(rules, rules.applied(id = 1L, before = flags, after = flags))
    }
}
