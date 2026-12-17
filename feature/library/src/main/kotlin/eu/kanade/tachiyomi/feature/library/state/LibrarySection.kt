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

/** The event that folds or unfolds this section, or null when the section cannot fold. */
fun LibrarySection.collapseEvent(): LibraryEvent.CollapseEvent? {
    val groupKey = key
    val dynamicKey = collapseKey

    return when {
        groupKey is LibraryGroupKey.Category -> {
            LibraryEvent.CategoryCollapsedToggled(groupKey.category?.id ?: UNCATEGORIZED_CATEGORY_ID)
        }

        dynamicKey != null -> {
            LibraryEvent.DynamicGroupCollapsedToggled(dynamicKey)
        }

        else -> {
            null
        }
    }
}
