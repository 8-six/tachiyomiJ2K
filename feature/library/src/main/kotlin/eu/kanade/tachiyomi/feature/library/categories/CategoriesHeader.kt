package eu.kanade.tachiyomi.feature.library.categories

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The title over the categories, with the button that makes one. */
@Composable
internal fun CategoriesHeader(onCreate: () -> Unit) {
    TachiSheetHeader(
        title = stringResource(R.string.library_your_categories),
        edge = TachiTokens.ListHorizontalMargin,
        actions = { TachiTextButton(onClick = onCreate) { Text(text = stringResource(R.string.library_new)) } },
    )
}

/**
 * The header while [count] categories with [workCount] works are selected; [isHidden] says that all of them are out of
 * the library.
 */
@Composable
internal fun CategorySelectionHeader(
    count: Int,
    workCount: Int,
    isHidden: Boolean,
    actions: CategorySelectionActions,
) {
    TachiSheetHeader(
        title = pluralStringResource(id = R.plurals.library_selected_count, count = count, count),
        edge = TachiTokens.ListHorizontalMargin,
        navigation = {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(UiR.string.ui_selection_close),
                onClick = actions.onClose,
            )
        },
        actions = {
            HeaderAction(
                label = stringResource(R.string.library_update),
                icon = R.drawable.ic_refresh_24dp,
                onClick = actions.onUpdate,
            )
            HeaderAction(
                label = pluralStringResource(id = R.plurals.library_mark_as_read, count = workCount),
                icon = R.drawable.ic_done_all_24dp,
                onClick = actions.onMarkRead,
            )
            HeaderAction(
                label = stringResource(if (isHidden) R.string.library_show else R.string.library_hide),
                icon = if (isHidden) R.drawable.ic_eye_outline_24dp else R.drawable.ic_eye_off_outline_24dp,
                onClick = actions.onHide,
            )
            HeaderAction(
                label = stringResource(UiR.string.ui_delete),
                icon = R.drawable.ic_delete_outline_24dp,
                onClick = actions.onDelete,
            )
        },
    )
}

@Composable
private fun HeaderAction(
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    TachiIconButton(icon = ImageVector.vectorResource(icon), contentDescription = label, onClick = onClick)
}
