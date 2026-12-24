package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState

@Composable
internal fun EntryEditor(
    edit: WorkEditState,
    onEditEvent: (EntryEditEvent) -> Unit,
) {
    EditWorkSheet(
        state = edit,
        onPickCover = rememberCoverPicker { uri -> onEditEvent(EntryEditEvent.CoverPicked(uri)) },
        onEvent = onEditEvent,
    )
}

// The system's photo picker, limited to pictures.
@Composable
internal fun rememberCoverPicker(onPick: (uri: String) -> Unit): () -> Unit {
    val report by rememberUpdatedState(onPick)
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { picked -> report(picked.toString()) }
        }

    return remember(picker, context) {
        {
            context.launchPicker {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }
}
