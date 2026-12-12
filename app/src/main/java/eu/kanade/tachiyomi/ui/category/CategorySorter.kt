package eu.kanade.tachiyomi.ui.category

import eu.kanade.tachiyomi.data.database.models.Category

// 8SIX -->

/** One-time sorts of the user's categories; the result becomes their order, so library tabs follow it. */
enum class CategorySortMode {
    NameAscending,
    NameDescending,
    DateAddedNewest,
    DateAddedOldest,
    DateModifiedNewest,
}

object CategorySorter {
    /**
     * Sorts siblings only: each subcategory stays right after its parent, sorted among the other
     * subcategories of that parent. Categories created before dates were recorded (date 0) fall
     * back to their creation order, which is their id.
     */
    fun sorted(
        categories: List<Category>,
        mode: CategorySortMode,
    ): List<Category> {
        val comparator: Comparator<Category> =
            when (mode) {
                CategorySortMode.NameAscending -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                CategorySortMode.NameDescending -> compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
                CategorySortMode.DateAddedNewest -> compareByDescending<Category> { it.dateAdded }.thenByDescending { it.id ?: 0 }
                CategorySortMode.DateAddedOldest -> compareBy<Category> { it.dateAdded }.thenBy { it.id ?: 0 }
                CategorySortMode.DateModifiedNewest ->
                    compareByDescending<Category> { it.dateModified.takeIf { date -> date > 0 } ?: it.dateAdded }
                        .thenByDescending { it.id ?: 0 }
            }
        val ids = categories.mapNotNull { it.id }.toSet()
        val children = categories.filter { it.parentId != 0 && it.parentId in ids }.groupBy { it.parentId }
        val result = ArrayList<Category>(categories.size)
        val added: MutableSet<Category> = java.util.Collections.newSetFromMap(java.util.IdentityHashMap())

        fun add(category: Category) {
            if (!added.add(category)) return
            result += category
            children[category.id]?.sortedWith(comparator)?.forEach(::add)
        }
        categories
            .filter { it.parentId == 0 || it.parentId !in ids }
            .sortedWith(comparator)
            .forEach(::add)
        // Parents pointing at each other would never be reached from the top level: keep them anyway
        categories.filter { it !in added }.sortedWith(comparator).forEach(::add)
        return result
    }
}
// 8SIX <--
