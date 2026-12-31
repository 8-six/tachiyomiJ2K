package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryGrouping

internal fun LibraryPreferencesAdapter.persistCategorySelection(selected: LibraryUiState) {
    val categoryId = selected.selectedCategoryId
    val category = selected.categories.firstOrNull { tab -> tab.id == categoryId }
    val order =
        if (categoryId == null || categoryId == UNCATEGORIZED_CATEGORY_ID) {
            LibraryPreferenceSnapshot.ALL_CATEGORY_ORDER
        } else {
            category?.order ?: return
        }

    val isFirst = category != null && selected.categories.firstOrNull()?.id == category.id

    setLastUsedCategory(order)
    setLastUsedCategoryAtTop(isFirst)
}

internal fun LibraryPreferencesAdapter.persistCollapsedSections(state: LibraryUiState) {
    if (state.grouping == LibraryGrouping.CATEGORY || state.grouping == LibraryGrouping.UNGROUPED) {
        setCollapsedCategories(state.collapsedCategoryIds)
    } else {
        setCollapsedDynamicGroups(state.collapsedDynamicGroups)
    }
}
