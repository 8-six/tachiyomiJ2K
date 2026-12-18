package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest

@Immutable
data class LibrarySection(
    val key: LibraryGroupKey,
    val title: String? = null,
    val collapseKey: String? = null,
    val entries: List<LibraryEntryItem> = emptyList(),
    val itemCount: Int = entries.size,
    val unreadCount: Int = entries.sumOf { entry -> entry.unreadCount },
    val isCollapsed: Boolean = false,
    /** The order this section's entries follow: its category's own sort, or the library sort. */
    val sorting: LibrarySorting = LibrarySorting(),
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

/** True while [request] updates this section: the whole library, its category or a set that holds its works. */
fun LibrarySection.isUpdatedBy(request: LibraryUpdateRequest?): Boolean {
    if (request == null) return false

    val categoryId = (key as? LibraryGroupKey.Category)?.category?.id
    val isWholeLibrary = request.categoryId == null && request.keys.isEmpty()

    val isCategory = request.categoryId != null && request.categoryId == categoryId

    return isWholeLibrary || isCategory || entries.any { entry -> entry.key in request.keys }
}
