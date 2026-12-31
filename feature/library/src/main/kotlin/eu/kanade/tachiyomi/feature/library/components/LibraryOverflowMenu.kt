package eu.kanade.tachiyomi.feature.library.components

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
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val LIBRARY_MORE_TAG = "library_more_action"

/** The menu beside the library's title. [overflowItems] are the app's own, and get the call that closes the menu. */
@Composable
internal fun LibraryOverflowMenu(
    onUpdate: () -> Unit,
    onRandom: () -> Unit,
    onAppearance: () -> Unit,
    modifier: Modifier = Modifier,
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit = {},
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val pick = { action: () -> Unit ->
        isExpanded = false
        action()
    }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(LIBRARY_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            LibraryMenuItem(
                label = stringResource(R.string.library_update),
                icon = R.drawable.ic_sync_24dp,
                onClick = { pick(onUpdate) },
            )
            LibraryMenuItem(
                label = stringResource(R.string.library_random),
                icon = R.drawable.ic_shuffle_24dp,
                onClick = { pick(onRandom) },
            )
            LibraryMenuItem(
                label = stringResource(R.string.library_appearance),
                icon = R.drawable.ic_tune_24dp,
                onClick = { pick(onAppearance) },
            )
            TachiMenuDivider()
            overflowItems { isExpanded = false }
        }
    }
}
