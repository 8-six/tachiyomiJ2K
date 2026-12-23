package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.Category
import eu.kanade.tachiyomi.domain.library.categoryTree

/**
 * The categories in the order every list shows them: kind by kind, subcategories right after their parent. The one
 * place that decides it, so the library, its selector, the dialogs and the category screen agree.
 */
internal fun List<Category>.inTreeOrder(): List<Category> =
    groupBy { category -> category.kind }
        .values
        .flatMap { ofKind ->
            categoryTree(items = ofKind, name = { row -> row.name }, parentName = { row -> row.parent_name })
                .map { node -> node.item }
        }

/**
 * The order number each category is shown with, what the library sorts its sections by: its kind's saved numbers,
 * handed out in tree order and kept apart. Categories already in tree order keep theirs, so J2K's stored
 * `last_used_category`, which names a category by this number, still finds it.
 */
internal fun List<Category>.treeOrders(): Map<Long, Int> {
    val orders = mutableMapOf<Long, Int>()

    for (ofKind in inTreeOrder().groupBy { category -> category.kind }.values) {
        val saved = ofKind.map { category -> category.sort_order.toInt() }.sorted()
        var previous = Int.MIN_VALUE

        for ((category, order) in ofKind.zip(saved)) {
            previous = order.coerceAtLeast(previous + 1)
            orders[category.id] = previous
        }
    }

    return orders
}
