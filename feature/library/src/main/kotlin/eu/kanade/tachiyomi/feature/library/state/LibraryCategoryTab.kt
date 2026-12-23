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
)
