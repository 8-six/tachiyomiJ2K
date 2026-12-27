package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.overlays.EntryCoverClipboard
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.coverModel
import eu.kanade.tachiyomi.feature.manga.state.isCoverResettable

// As tall as the three rows beside it.
private val CoverWidth = 100.dp
private const val COVER_RATIO = 2f / 3f
private const val TITLE_MAX_LINES = 3

/** The cover beside the title and the names, as the details page shows them. */
@Composable
internal fun EditWorkHeader(
    state: WorkEditState,
    form: WorkEditForm,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val source = state.source

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = TachiTokens.CardMargin),
        horizontalArrangement = Arrangement.spacedBy(scaled(12.dp)),
    ) {
        EditableCover(state = state, onPickCover = onPickCover, onEvent = onEvent)
        TachiCardGroups(modifier = Modifier.weight(1f), margin = 0.dp) {
            EditTextRow(
                state = form.title,
                source = source.title,
                label = R.string.entry_edit_title,
                maxLines = TITLE_MAX_LINES,
            )
            EditTextRow(state = form.author, source = source.author, label = R.string.entry_edit_author)
            EditTextRow(state = form.artist, source = source.artist, label = R.string.entry_edit_artist)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EditableCover(
    state: WorkEditState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    Box {
        Box(
            modifier =
                Modifier
                    .width(CoverWidth)
                    .aspectRatio(COVER_RATIO)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button) { isMenuOpen = true },
            contentAlignment = Alignment.Center,
        ) {
            CoverImage(model = state.coverModel, contentDescription = null, modifier = Modifier.matchParentSize())

            if (state.isCoverLoading) TachiLoadingIndicator(modifier = Modifier.size(40.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.align(Alignment.BottomEnd).padding(scaled(6.dp)),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add_photo_24dp),
                    contentDescription = stringResource(R.string.entry_edit_change_cover),
                    modifier = Modifier.padding(scaled(6.dp)).size(18.dp),
                )
            }
        }

        CoverMenu(
            isOpen = isMenuOpen,
            isResettable = state.isCoverResettable,
            onDismiss = { isMenuOpen = false },
            onPickCover = onPickCover,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun CoverMenu(
    isOpen: Boolean,
    isResettable: Boolean,
    onDismiss: () -> Unit,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val context = LocalContext.current
    // The clipboard may change while another app has the focus. This is the sheet's own window, not the page's.
    val isFocused = LocalWindowInfo.current.isWindowFocused
    val hasPicture = remember(isFocused) { EntryCoverClipboard.hasPicture(context) }

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        CoverMenuItem(text = R.string.entry_edit_cover_from_gallery, icon = R.drawable.ic_add_photo_24dp) {
            onDismiss()
            onPickCover()
        }

        if (hasPicture) {
            CoverMenuItem(text = R.string.entry_cover_paste, icon = R.drawable.ic_content_paste_24dp) {
                onDismiss()
                EntryCoverClipboard.picture(context)?.let { uri -> onEvent(EntryEditEvent.CoverPicked(uri.toString())) }
            }
        }

        if (isResettable) {
            CoverMenuItem(text = R.string.entry_edit_reset_cover, icon = R.drawable.ic_history_24dp) {
                onDismiss()
                onEvent(EntryEditEvent.CoverReset)
            }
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
