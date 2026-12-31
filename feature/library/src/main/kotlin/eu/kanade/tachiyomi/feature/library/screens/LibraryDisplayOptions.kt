package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.library.components.LibraryPanel
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

/** The library's panel over another screen; Settings > Library opens it. Its categories stay with that screen. */
@Composable
fun LibraryDisplayOptions(
    viewModel: LibraryViewModel,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LibraryPanel(
        state = state,
        gridWidthPx = 0,
        onEvent = viewModel::onEvent,
        onDismiss = onDismiss,
        isEditOffered = false,
    )
}
