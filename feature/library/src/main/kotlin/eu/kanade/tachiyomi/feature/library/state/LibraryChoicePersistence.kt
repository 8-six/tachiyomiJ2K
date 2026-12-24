package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryGrouping

internal fun LibraryPreferencesAdapter.persistCategorySelection(selected: LibraryUiState) {
    val categoryId = selected.selectedCategoryId
    val category = selected.currentCategories.firstOrNull { tab -> tab.id == categoryId }
    val order =
        if (categoryId == null || categoryId == UNCATEGORIZED_CATEGORY_ID) {
            LibraryPreferenceSnapshot.ALL_CATEGORY_ORDER
        } else {
            category?.order ?: return
        }

    val isFirst = category != null && selected.currentCategories.firstOrNull()?.id == category.id

    setLastUsedCategory(selected.selectedKind, order)
    setLastUsedCategoryAtTop(selected.selectedKind, isFirst)
}

internal fun LibraryPreferencesAdapter.persistCollapsedSections(state: LibraryUiState) {
    if (state.grouping == LibraryGrouping.CATEGORY || state.grouping == LibraryGrouping.UNGROUPED) {
        setCollapsedCategories(state.collapsedCategoryIds)
    } else {
        setCollapsedDynamicGroups(state.collapsedDynamicGroups)
    }
}
