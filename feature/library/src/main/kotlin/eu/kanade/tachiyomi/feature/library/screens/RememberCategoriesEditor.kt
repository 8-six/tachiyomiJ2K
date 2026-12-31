package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.library.categories.CategoriesEditor
import eu.kanade.tachiyomi.feature.library.categories.CategoriesViewModel
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

/** The categories of [viewModel] for the panel. The [library] reads again after each change of them. */
@Composable
internal fun rememberCategoriesEditor(
    viewModel: CategoriesViewModel,
    library: LibraryViewModel,
): CategoriesEditor {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SideEffect(state.categories) { if (!state.isLoading) library.onEvent(LibraryEvent.Resumed) }

    return remember(state, viewModel) { CategoriesEditor(state = state, onEvent = viewModel::onEvent) }
}
