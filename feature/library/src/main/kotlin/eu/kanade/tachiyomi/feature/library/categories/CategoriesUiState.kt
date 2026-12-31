package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

@Immutable
data class CategoriesUiState(
    val categories: CategoryRows = CategoryRows(),
    val isLoading: Boolean = true,
    val notice: CategoriesNotice? = null,
    val rules: CategoryRules = CategoryRules(),
)
