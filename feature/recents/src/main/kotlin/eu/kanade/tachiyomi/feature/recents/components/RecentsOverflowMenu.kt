package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.recents.R

const val RECENTS_MORE_TAG = "recents_more_action"

/**
 * J2K's ⋮ at the end of the Recents search card. The app fills it with its main overflow (incognito, Settings,
 * Statistics, About and Help); [overflowItems] gets the call that closes the menu.
 */
@Composable
internal fun RecentsOverflowMenu(overflowItems: @Composable (onDismiss: () -> Unit) -> Unit) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.recents_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(RECENTS_MORE_TAG),
        )

        TachiDropdownMenu(isExpanded = isExpanded, onDismiss = { isExpanded = false }) {
            overflowItems { isExpanded = false }
        }
    }
}
