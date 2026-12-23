package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The order on screen: [saved] until a drag or a move changes it, then the new one until the save comes back. */
@Stable
internal class CategoryOrder(
    private val saved: CategoryRows,
) {
    var rows by mutableStateOf(saved.items)
        private set

    /** Puts the category [from], with its subcategories, where its sibling [to] is, during a drag. */
    fun trade(
        from: Long,
        to: Long,
    ) {
        rows =
            rows.moving(
                from = rows.indexOfFirst { row -> row.id == from },
                to = rows.indexOfFirst { row -> row.id == to },
            )
    }

    /** Moves the row at [index] to [to] and returns the ids to save, or null when nothing changed. */
    fun move(
        index: Int,
        to: Int,
    ): List<Long>? {
        rows = rows.moving(from = index, to = to)

        return drop()
    }

    /** The ids to save after a drag, or null when the order is the saved one. */
    fun drop(): List<Long>? = rows.takeIf { it != saved.items }?.map { row -> row.id }

    fun cancel() {
        rows = saved.items
    }
}

/**
 * The row at [from] moved, with its subcategories, to the place of the sibling that holds the row at [to]. A place
 * outside its siblings changes nothing: a category's parent is chosen in Manage category.
 */
internal fun List<CategoryRow>.moving(
    from: Int,
    to: Int,
): List<CategoryRow> {
    if (from !in indices || to !in indices || from == to) return this

    val moved = this[from]
    var target: CategoryRow? = this[to]

    while (target != null && parentOf(target) != parentOf(moved)) {
        val parent = parentOf(target)

        target = firstOrNull { row -> row.name == parent }
    }

    return if (target == null || target.id == moved.id) {
        this
    } else {
        val block = subtree(moved)
        val rest = this - block.toSet()
        val at = if (to > from) rest.indexOf(subtree(target).last()) + 1 else rest.indexOf(target)

        rest.toMutableList().apply { addAll(at, block) }
    }
}

/** The index of the sibling before (-1) or after (1) the row at [index], or null when there is none. */
internal fun List<CategoryRow>.siblingIndex(
    index: Int,
    step: Int,
): Int? {
    val parent = parentOf(this[index])
    val siblings = indices.filter { other -> parentOf(this[other]) == parent }

    return siblings.getOrNull(siblings.indexOf(index) + step)
}

// The parent's name when it is listed here; a missing one counts as none.
private fun List<CategoryRow>.parentOf(row: CategoryRow): String? =
    row.details.parentName?.takeIf { parent -> parent != row.name && any { other -> other.name == parent } }

// The row and everything under it, in list order.
private fun List<CategoryRow>.subtree(root: CategoryRow): List<CategoryRow> {
    val names = mutableSetOf(root.name)
    val found = mutableListOf(root)

    for (row in drop(indexOf(root) + 1)) {
        if (parentOf(row) !in names) break

        names += row.name
        found += row
    }

    return found
}
