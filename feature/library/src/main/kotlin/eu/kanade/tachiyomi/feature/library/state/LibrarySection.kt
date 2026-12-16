package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey

@Immutable
data class LibrarySection(
    val key: LibraryGroupKey,
    val title: String? = null,
    val collapseKey: String? = null,
    val entries: List<LibraryEntryItem> = emptyList(),
    val itemCount: Int = entries.size,
    val unreadCount: Int = entries.sumOf { entry -> entry.unreadCount },
    val isCollapsed: Boolean = false,
)
