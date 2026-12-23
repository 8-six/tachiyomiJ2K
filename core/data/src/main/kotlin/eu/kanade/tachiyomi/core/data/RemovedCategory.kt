package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.Category as CategoryRow

/**
 * A deleted category kept whole, with its id and its works, so undo brings it back unchanged and
 * every preference that names the category by id keeps working.
 */
class RemovedCategory internal constructor(
    internal val row: CategoryRow,
    internal val members: List<CategoryMember>,
    internal val childIds: List<Long> = emptyList(),
) {
    val key: CategoryKey
        get() = CategoryKey(kind = enumValueOf(row.kind), name = row.name)
}
