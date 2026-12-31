package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.R

/**
 * J2K's action mode in the toolbar's place: close, what [title] says about the picks, select all and invert. The
 * actions on the picks are in [TachiSelectionActions], at the bottom of the page.
 */
@Suppress("LongParameterList") // The title, the three actions and the menu of picks.
@Composable
fun TachiSelectionTopBar(
    title: @Composable () -> Unit,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onInvert: () -> Unit,
    modifier: Modifier = Modifier,
    /** Takes the place of select all and invert, on a page that offers more ways to pick. */
    picks: (@Composable () -> Unit)? = null,
) {
    TachiTopBar(
        title = title,
        modifier = modifier,
        navigationIcon = {
            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.ui_selection_close),
                onClick = onClose,
            )
        },
        actions = {
            if (picks != null) {
                picks()
            } else {
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_select_all_24dp),
                    contentDescription = stringResource(R.string.ui_select_all),
                    onClick = onSelectAll,
                )
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_flip_to_back_24dp),
                    contentDescription = stringResource(R.string.ui_selection_invert),
                    onClick = onInvert,
                )
            }
        },
        isTransparent = true,
    )
}
