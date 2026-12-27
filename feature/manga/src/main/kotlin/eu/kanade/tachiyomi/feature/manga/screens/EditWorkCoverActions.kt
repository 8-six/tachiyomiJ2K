package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.ConnectedAction
import eu.kanade.tachiyomi.feature.manga.components.ConnectedActions
import eu.kanade.tachiyomi.feature.manga.overlays.EntryCoverClipboard
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.coverModel
import eu.kanade.tachiyomi.feature.manga.state.isCoverResettable

/** What can be done to the cover the carousel stopped at. */
@Composable
internal fun EditWorkCoverActions(
    state: WorkEditState,
    onPickCover: () -> Unit,
    onPage: (EditSheetPage) -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val context = LocalContext.current
    var isMenuOpen by remember { mutableStateOf(false) }

    val image =
        ConnectedAction(
            icon = painterResource(R.drawable.ic_photo_24dp),
            label = stringResource(R.string.entry_edit_cover_image),
            description = stringResource(R.string.entry_edit_cover_from_gallery),
            isActive = isMenuOpen,
            // Only a picture in the clipboard leaves something to choose.
            onClick = { if (EntryCoverClipboard.hasPicture(context)) isMenuOpen = true else onPickCover() },
        )
    val frame =
        ConnectedAction(
            icon = painterResource(R.drawable.ic_crop_24dp),
            label = stringResource(R.string.entry_edit_cover_frame),
            description = stringResource(R.string.entry_cover_frame_title),
            isEnabled = state.coverModel != null,
            onClick = { onPage(EditSheetPage.FRAME) },
        )
    val all =
        ConnectedAction(
            icon = painterResource(R.drawable.ic_grid_view_24dp),
            label = stringResource(R.string.entry_edit_cover_see_all),
            isEnabled = !state.lookup?.covers.isNullOrEmpty(),
            onClick = { onPage(EditSheetPage.COVERS) },
        )
    val original =
        ConnectedAction(
            icon = painterResource(R.drawable.ic_history_24dp),
            label = stringResource(R.string.entry_cover_original),
            description = stringResource(R.string.entry_edit_reset_cover),
            isEnabled = state.isCoverResettable,
            onClick = { onEvent(EntryEditEvent.CoverReset) },
        )

    Box {
        ConnectedActions(actions = listOf(image, frame, all, original), color = tachiCardColor())
        ImageMenu(
            isOpen = isMenuOpen,
            onDismiss = { isMenuOpen = false },
            onPickCover = onPickCover,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun ImageMenu(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val context = LocalContext.current

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        CoverMenuItem(text = R.string.entry_edit_cover_from_gallery, icon = R.drawable.ic_photo_24dp) {
            onDismiss()
            onPickCover()
        }

        CoverMenuItem(text = R.string.entry_cover_paste, icon = R.drawable.ic_content_paste_24dp) {
            onDismiss()
            EntryCoverClipboard.picture(context)?.let { uri -> onEvent(EntryEditEvent.CoverPicked(uri.toString())) }
        }
    }
}

@Composable
private fun CoverMenuItem(
    text: Int,
    icon: Int,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(text)) },
        onClick = onClick,
        leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null) },
    )
}
