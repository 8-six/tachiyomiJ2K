package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.domain.library.categoryTree

/**
 * Sorts categories once, as J2K does. Subcategories stay right after their parent, sorted among
 * their siblings; when the chosen dates were never recorded, the sort falls back to name A–Z.
 */
object CategorySorter {
    fun sorted(
        categories: List<CategoryRecord>,
        mode: CategorySortMode,
    ): List<CategoryRecord> {
        val comparator = mode.withDateFallback(categories).comparator()

        return categoryTree(
            items = categories.sortedWith(comparator),
            name = { record -> record.name },
            parentName = { record -> record.parentName },
        ).map { node -> node.item }
    }

    private fun CategorySortMode.withDateFallback(categories: List<CategoryRecord>): CategorySortMode {
        val hasDates =
            when (this) {
                CategorySortMode.NAME_ASCENDING, CategorySortMode.NAME_DESCENDING -> {
                    true
                }

                CategorySortMode.DATE_ADDED_NEWEST, CategorySortMode.DATE_ADDED_OLDEST -> {
                    categories.any { record -> record.dateAdded > 0 }
                }

                CategorySortMode.DATE_MODIFIED_NEWEST -> {
                    categories.any { record -> record.dateModified > 0 || record.dateAdded > 0 }
                }
            }

        return if (hasDates) this else CategorySortMode.NAME_ASCENDING
    }

    private fun CategorySortMode.comparator(): Comparator<CategoryRecord> =
        when (this) {
            CategorySortMode.NAME_ASCENDING -> {
                compareBy<CategoryRecord> { record -> record.name.lowercase() }
                    .thenBy { record -> record.name }
            }

            CategorySortMode.NAME_DESCENDING -> {
                compareByDescending<CategoryRecord> { record -> record.name.lowercase() }
                    .thenByDescending { record -> record.name }
            }

            CategorySortMode.DATE_ADDED_NEWEST -> {
                compareByDescending<CategoryRecord> { record -> record.dateAdded }
                    .thenBy { record -> record.name.lowercase() }
            }

            CategorySortMode.DATE_ADDED_OLDEST -> {
                compareBy<CategoryRecord> { record -> record.dateAdded }
                    .thenBy { record -> record.name.lowercase() }
            }

            CategorySortMode.DATE_MODIFIED_NEWEST -> {
                compareByDescending<CategoryRecord> { record -> record.modifiedAt() }
                    .thenBy { record -> record.name.lowercase() }
            }
        }

    private fun CategoryRecord.modifiedAt(): Long = dateModified.takeIf { date -> date > 0 } ?: dateAdded
}
