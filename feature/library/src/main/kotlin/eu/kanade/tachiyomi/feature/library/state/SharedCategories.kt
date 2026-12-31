package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.categoryTree

/**
 * The manga and novel categories as one list, where two of the same name are one: it takes the manga one's id, sort and
 * parent, and names both rows in [LibraryCategory.ids]. Each keeps its stored place, a novel one after the manga one
 * that has the same.
 */
internal fun sharedCategories(
    manga: List<LibraryCategory>,
    novels: List<LibraryCategory>,
): List<LibraryCategory> {
    val merged =
        (manga + novels)
            .groupBy { category -> category.name.lowercase() }
            .values
            .map { rows -> rows.first().copy(ids = rows.mapTo(linkedSetOf()) { row -> row.id }) }
            .sortedBy { category -> category.order }

    val tree =
        categoryTree(
            items = merged,
            name = { category -> category.name },
            parentName = { category -> category.parentName },
        )
    var previous = Int.MIN_VALUE

    // Two categories never share a place: the last one used is stored by it.
    return tree.map { node ->
        val order = if (previous == Int.MIN_VALUE) node.item.order else node.item.order.coerceAtLeast(previous + 1)

        previous = order
        node.item.copy(order = order)
    }
}

/** Each entry with the category of [shared] its own one became. */
internal fun List<LibraryEntry>.inShared(shared: List<LibraryCategory>): List<LibraryEntry> {
    val byId = shared.flatMap { category -> category.ids.map { id -> id to category } }.toMap()

    return map { entry ->
        val category = entry.details.category?.let { own -> byId[own.id] ?: own }

        if (category == entry.details.category) entry else entry.copy(details = entry.details.copy(category = category))
    }
}
