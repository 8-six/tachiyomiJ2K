package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Row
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
@Composable
fun TachiSelectionTopBar(
    title: @Composable () -> Unit,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onInvert: () -> Unit,
    modifier: Modifier = Modifier,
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
        actions = { TachiSelectionPicks(onSelectAll = onSelectAll, onInvert = onInvert) },
        isTransparent = true,
    )
}

/** Select all and invert, at the end of a selection's bar. */
@Composable
fun TachiSelectionPicks(
    onSelectAll: () -> Unit,
    onInvert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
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
}
