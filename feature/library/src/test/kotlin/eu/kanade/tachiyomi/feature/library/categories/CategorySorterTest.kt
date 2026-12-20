package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CategorySorterTest {
    @Test
    fun `name sorts ignore case`() {
        val records = listOf(record("Reading"), record("later"), record("Done"))

        assertEquals(
            listOf("Done", "later", "Reading"),
            names(CategorySorter.sorted(records, CategorySortMode.NAME_ASCENDING)),
        )
        assertEquals(
            listOf("Reading", "later", "Done"),
            names(CategorySorter.sorted(records, CategorySortMode.NAME_DESCENDING)),
        )
    }

    @Test
    fun `date added sorts newest and oldest first`() {
        val records =
            listOf(
                record("Old", dateAdded = 10),
                record("New", dateAdded = 30),
                record("Middle", dateAdded = 20),
            )

        assertEquals(
            listOf("New", "Middle", "Old"),
            names(CategorySorter.sorted(records, CategorySortMode.DATE_ADDED_NEWEST)),
        )
        assertEquals(
            listOf("Old", "Middle", "New"),
            names(CategorySorter.sorted(records, CategorySortMode.DATE_ADDED_OLDEST)),
        )
    }

    @Test
    fun `date modified uses date added when the modified date was never recorded`() {
        val records =
            listOf(
                record("Modified", dateAdded = 10, dateModified = 40),
                record("AddedOnly", dateAdded = 30),
                record("Older", dateAdded = 20, dateModified = 20),
            )

        assertEquals(
            listOf("Modified", "AddedOnly", "Older"),
            names(CategorySorter.sorted(records, CategorySortMode.DATE_MODIFIED_NEWEST)),
        )
    }

    @Test
    fun `date sorts fall back to name when no category has dates`() {
        val records = listOf(record("Reading"), record("Done"), record("Later"))

        assertEquals(
            listOf("Done", "Later", "Reading"),
            names(CategorySorter.sorted(records, CategorySortMode.DATE_ADDED_NEWEST)),
        )
        assertEquals(
            listOf("Done", "Later", "Reading"),
            names(CategorySorter.sorted(records, CategorySortMode.DATE_MODIFIED_NEWEST)),
        )
    }

    @Test
    fun `subcategories stay right after their parent`() {
        val records =
            listOf(
                record("Reading"),
                record("Chapter", parentName = "Reading"),
                record("Done"),
            )

        assertEquals(
            listOf("Done", "Reading", "Chapter"),
            names(CategorySorter.sorted(records, CategorySortMode.NAME_ASCENDING)),
        )
    }

    private fun record(
        name: String,
        dateAdded: Long = 0,
        dateModified: Long = 0,
        parentName: String? = null,
    ): CategoryRecord =
        CategoryRecord(
            name = name,
            kind = MediaKind.MANGA,
            parentName = parentName,
            dateAdded = dateAdded,
            dateModified = dateModified,
        )

    private fun names(records: List<CategoryRecord>): List<String> = records.map { record -> record.name }
}
