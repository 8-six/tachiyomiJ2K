package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.categoryTree

/** The categories of one kind in their saved order. */
@Immutable
data class CategoryRows(
    val items: List<CategoryRow> = emptyList(),
)

/** Whether [name] is already used by a category other than [exceptId], ignoring case like J2K. */
internal fun CategoryRows.isNameTaken(
    name: String,
    exceptId: Long? = null,
): Boolean = items.any { row -> row.id != exceptId && row.name.equals(name.trim(), ignoreCase = true) }

/** The key of the row with [id] in the tab of [kind], or null when it isn't listed. */
internal fun CategoryRows.keyOf(
    kind: MediaKind,
    id: Long,
): CategoryKey? = items.firstOrNull { row -> row.id == id }?.let { row -> CategoryKey(kind = kind, name = row.name) }

private const val MAX_DEPTH = 4

/** The rows as a tree, each with its depth counted like J2K: at most four. */
internal fun CategoryRows.withDepths(): CategoryRows =
    CategoryRows(
        categoryTree(items = items, name = { row -> row.name }, parentName = { row -> row.details.parentName })
            .map { node -> node.item.copy(depth = node.depth.coerceAtMost(MAX_DEPTH)) },
    )
