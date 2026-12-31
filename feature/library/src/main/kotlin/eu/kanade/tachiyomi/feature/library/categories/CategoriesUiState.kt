package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** The category setting that asks where each new work goes. */
internal const val NEW_WORKS_ASK = -1

@Immutable
data class CategoriesUiState(
    val categories: CategoryRows = CategoryRows(),
    val isLoading: Boolean = true,
    val notice: CategoriesNotice? = null,
    val rules: CategoryRules = CategoryRules(),
    /** The rows of the categories left out of the library's list. */
    val hiddenIds: Set<Long> = emptySet(),
    /** The category the library opens on, 0 for the last one seen. */
    val openingId: Int = 0,
    /** Where a new work goes: a category's id, 0 for the default one, or below that to ask. */
    val newWorksId: Int = NEW_WORKS_ASK,
)
