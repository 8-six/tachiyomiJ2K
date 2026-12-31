package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.library.categories.CategoriesViewModel
import eu.kanade.tachiyomi.feature.library.components.LibraryPanel
import eu.kanade.tachiyomi.feature.library.components.LibraryPanelPage
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

/** The library's panel over another screen, on its categories with [isOnCategories]; Settings > Library opens it. */
@Composable
fun LibraryDisplayOptions(
    viewModel: LibraryViewModel,
    categoriesViewModel: CategoriesViewModel,
    onDismiss: () -> Unit,
    isOnCategories: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LibraryPanel(
        state = state,
        editor = rememberCategoriesEditor(viewModel = categoriesViewModel, library = viewModel),
        gridWidthPx = 0,
        onEvent = viewModel::onEvent,
        onDismiss = onDismiss,
        initialPage = if (isOnCategories) LibraryPanelPage.CATEGORIES else LibraryPanelPage.DISPLAY,
    )
}
