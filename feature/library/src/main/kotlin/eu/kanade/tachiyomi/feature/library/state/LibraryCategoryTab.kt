package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

@Immutable
data class LibraryCategoryTab(
    val id: Long,
    val name: String,
    val order: Int,
    val mangaSort: Char? = null,
    val itemCount: Int = 0,
    val isCollapsed: Boolean = false,
    val parentName: String? = null,
    /** Its rows in the database, one for each kind of work it holds. */
    val ids: Set<Long> = setOf(id),
) {
    /** "Parent › Child", as a header names a subcategory. */
    val displayName: String
        get() = parentName?.let { parent -> "$parent › $name" } ?: name
}
