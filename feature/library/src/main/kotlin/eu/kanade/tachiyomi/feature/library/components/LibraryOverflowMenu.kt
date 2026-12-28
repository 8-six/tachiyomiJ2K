package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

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
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(LIBRARY_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            overflowItems { isExpanded = false }
            TachiDivider(
                modifier = Modifier.padding(vertical = scaled(4.dp)),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.library_import_backup)) },
                leadingIcon = {
                    Icon(painter = painterResource(R.drawable.ic_library_import_24dp), contentDescription = null)
                },
                enabled = isImportEnabled,
                onClick = {
                    isExpanded = false
                    onImportClick()
                },
            )
        }
    }
}
