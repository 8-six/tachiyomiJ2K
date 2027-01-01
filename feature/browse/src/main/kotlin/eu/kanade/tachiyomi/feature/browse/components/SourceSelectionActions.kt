package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.ConnectedAction
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionActions
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.feature.browse.state.picks
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_SELECTION_TAG = "source_selection"
const val SOURCE_SELECT_NEW_TAG = "source_select_new"
const val SOURCE_SELECTION_REMOVE_TAG = "source_selection_remove"

/** How many results are picked, in the search's place, and the ways to pick more. */
@Composable
internal fun SourceSelectionRow(
    count: Int,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiSelectionRow(
        count = count,
        label = { picked -> pluralStringResource(id = R.plurals.source_selected_count, count = picked, picked) },
        onClose = { onEvent(SourceEvent.SelectionCleared) },
        onSelectAll = { onEvent(SourceEvent.AllSelected) },
        onInvert = { onEvent(SourceEvent.SelectionInverted) },
        modifier = modifier,
    )
}

/**
 * The actions on the picked results, as many and in the same order whatever is picked. The first one adds what is
 * missing from the library, and takes the picks out of it once nothing is.
 */
@Composable
internal fun SourceSelectionActions(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picks = state.picks
    val hasNew = picks.any { pick -> !pick.isInLibrary }

    TachiSelectionActions(
        actions =
            listOf(
                if (hasNew) addAction(onEvent) else removeAction(onEvent),
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_label_24dp),
                    label = stringResource(UiR.string.ui_categories),
                    description = stringResource(R.string.source_move_to_categories),
                    onClick = { onEvent(SourceEvent.SelectionCategoriesOpened) },
                ),
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_share_24dp),
                    label = stringResource(UiR.string.ui_share),
                    isEnabled = state.hasWorkUrls,
                    onClick = { onEvent(SourceEvent.SelectionShared) },
                ),
            ),
        modifier = modifier.testTag(SOURCE_SELECTION_TAG),
    ) { isOpen, onDismiss ->
        SourceSelectionMenu(
            isOpen = isOpen,
            isRemovalShown = hasNew && picks.any { pick -> pick.isInLibrary },
            onDismiss = onDismiss,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun addAction(onEvent: (SourceEvent) -> Unit): ConnectedAction =
    ConnectedAction(
        icon = painterResource(R.drawable.ic_heart_24dp),
        label = stringResource(R.string.source_add),
        description = stringResource(R.string.source_add_to_library),
        onClick = { onEvent(SourceEvent.SelectionAdded) },
    )

@Composable
private fun removeAction(onEvent: (SourceEvent) -> Unit): ConnectedAction =
    ConnectedAction(
        icon = painterResource(R.drawable.ic_heart_off_24dp),
        label = stringResource(UiR.string.ui_remove),
        description = stringResource(R.string.source_remove_from_library),
        onClick = { onEvent(SourceEvent.SelectionRemovalAsked) },
    )

// Removing stands here only while the picks differ, since the first button adds then.
@Composable
private fun SourceSelectionMenu(
    isOpen: Boolean,
    isRemovalShown: Boolean,
    onDismiss: () -> Unit,
    onEvent: (SourceEvent) -> Unit,
) {
    val pick = { event: SourceEvent ->
        onDismiss()
        onEvent(event)
    }

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        TachiMenuAction(
            label = stringResource(R.string.source_select_new),
            icon = painterResource(UiR.drawable.ic_select_all_24dp),
            onClick = { pick(SourceEvent.NewSelected) },
            modifier = Modifier.testTag(SOURCE_SELECT_NEW_TAG),
        )

        if (isRemovalShown) {
            TachiMenuDivider()
            TachiMenuAction(
                label = stringResource(R.string.source_remove_from_library),
                icon = painterResource(R.drawable.ic_heart_off_24dp),
                isDestructive = true,
                onClick = { pick(SourceEvent.SelectionRemovalAsked) },
                modifier = Modifier.testTag(SOURCE_SELECTION_REMOVE_TAG),
            )
        }
    }
}

/** Asks before [count] picked works leave the library, as the library does. */
@Composable
internal fun SourceRemovePicksDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = pluralStringResource(id = R.plurals.source_remove_many_title, count = count, count)) },
        text = { Text(text = stringResource(R.string.source_remove_many_message)) },
        confirmButton = {
            TachiTextButton(onClick = onConfirm, modifier = Modifier.testTag(SOURCE_REMOVE_CONFIRM_TAG)) {
                Text(text = stringResource(UiR.string.ui_remove))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(UiR.string.ui_cancel)) }
        },
    )
}
