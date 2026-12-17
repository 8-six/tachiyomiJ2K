package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind

@Immutable
data class CategoriesUiState(
    val kind: MediaKind = MediaKind.MANGA,
    val categories: CategoryRows = CategoryRows(),
    val isLoading: Boolean = true,
    val notice: CategoriesNotice? = null,
    val rules: CategoryRules = CategoryRules(),
)
