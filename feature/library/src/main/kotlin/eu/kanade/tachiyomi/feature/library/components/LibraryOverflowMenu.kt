package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.library.R

const val LIBRARY_MORE_TAG = "library_more_action"

/**
 * The library overflow menu at the end of the search card: the app's [overflowItems] (J2K's incognito, Settings,
 * Statistics, About and Help), then Tachi's backup import. [overflowItems] gets the call that closes the menu.
 */
@Composable
internal fun LibraryOverflowMenu(
    isImportEnabled: Boolean,
    onImportClick: () -> Unit,
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit = {},
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.library_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(LIBRARY_MORE_TAG),
        )

        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            overflowItems { isExpanded = false }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_import_backup)) },
                enabled = isImportEnabled,
                onClick = {
                    isExpanded = false
                    onImportClick()
                },
            )
        }
    }
}
