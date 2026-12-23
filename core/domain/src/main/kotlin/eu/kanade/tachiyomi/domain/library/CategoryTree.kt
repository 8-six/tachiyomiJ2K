package eu.kanade.tachiyomi.domain.library

/**
 * [items], one kind's categories in their saved order, with each category's subcategories right after it. Siblings
 * keep the order they came in. A parent that is missing, or the category itself, counts as none; categories in a
 * cycle are kept, after the others.
 */
fun <T> categoryTree(
    items: List<T>,
    name: (T) -> String,
    parentName: (T) -> String?,
): List<CategoryNode<T>> {
    val names = items.mapTo(mutableSetOf(), name)
    val isChild = { item: T ->
        val parent = parentName(item)

        parent != null && parent != name(item) && parent in names
    }

    val children = items.filter(isChild).groupBy { item -> parentName(item) }
    val result = ArrayList<CategoryNode<T>>(items.size)
    val added = mutableSetOf<String>()

    fun add(
        item: T,
        depth: Int,
    ) {
        if (!added.add(name(item))) return

        result += CategoryNode(item = item, depth = depth)
        children[name(item)].orEmpty().forEach { child -> add(child, depth + 1) }
    }

    items.filterNot(isChild).forEach { item -> add(item, 0) }
    // A cycle can't be reached from the top level.
    items.forEach { item -> add(item, 0) }

    return result
}
