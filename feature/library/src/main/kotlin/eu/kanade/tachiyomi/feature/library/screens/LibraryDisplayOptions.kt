package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.library.components.LibraryDisplaySheet
import eu.kanade.tachiyomi.feature.library.components.displaySheetState
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

/** The library's display options over another screen, as J2K opens them from Settings > Library. */
@Composable
fun LibraryDisplayOptions(
    viewModel: LibraryViewModel,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LibraryDisplaySheet(
        state = state.displaySheetState(),
        onDisplayChange = { display -> viewModel.onEvent(LibraryEvent.DisplaySettingsChanged(display)) },
        onBadgesChange = { badges -> viewModel.onEvent(LibraryEvent.BadgeSettingsChanged(badges)) },
        // As in J2K, the settings have their own way to the categories.
        onEditCategories = null,
        onDismiss = onDismiss,
    )
}
