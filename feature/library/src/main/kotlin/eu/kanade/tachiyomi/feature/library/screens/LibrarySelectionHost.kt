package eu.kanade.tachiyomi.feature.library.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.library.components.LibraryBulkEditDialog
import eu.kanade.tachiyomi.feature.library.components.selectedCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

// Back ends the selection before it leaves the page. "Edit" and "Share" open over the library.
@Composable
internal fun LibrarySelectionHost(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
) {
    // Added as the selection starts, so it comes before what the page had open.
    if (state.isSelecting) BackHandler { onEvent(LibraryEvent.SelectionCleared) }

    state.bulkEdit?.let { form ->
        LibraryBulkEditDialog(form = form, covers = state.selectedCovers(), onEvent = onEvent)
    }

    LibraryShareEffect(text = state.shareText, onDone = { onEvent(LibraryEvent.ShareHandled) })
}

// J2K's selection "Share": the addresses, one a line, go to the system share sheet once.
@Composable
private fun LibraryShareEffect(
    text: String?,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val title = stringResource(UiR.string.ui_share)
    val done by rememberUpdatedState(onDone)

    DisposableEffect(text) {
        if (text != null) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)

            try {
                context.startActivity(Intent.createChooser(send, title))
            } catch (_: ActivityNotFoundException) {
                // No app can take the text; nothing else to offer.
            }

            done()
        }

        onDispose {}
    }
}
