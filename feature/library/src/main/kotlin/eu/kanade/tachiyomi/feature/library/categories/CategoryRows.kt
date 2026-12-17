package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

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
