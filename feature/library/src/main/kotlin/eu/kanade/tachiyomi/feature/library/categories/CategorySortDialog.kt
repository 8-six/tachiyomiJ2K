package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R

/** J2K's category sort menu: a pick sorts the categories at once and becomes their saved order. */
@Composable
internal fun CategorySortDialog(
    onSort: (CategorySortMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.library_sort_by)) },
        text = {
            Column {
                CategorySortMode.entries.forEach { mode ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = TachiTokens.TouchTarget)
                                .clickable(role = Role.Button, onClick = { onSort(mode) }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = stringResource(mode.labelRes()))
                    }
                }
            }
        },
        confirmButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}

private fun CategorySortMode.labelRes(): Int =
    when (this) {
        CategorySortMode.NAME_ASCENDING -> R.string.library_category_sort_name_asc
        CategorySortMode.NAME_DESCENDING -> R.string.library_category_sort_name_desc
        CategorySortMode.DATE_ADDED_NEWEST -> R.string.library_category_sort_added_newest
        CategorySortMode.DATE_ADDED_OLDEST -> R.string.library_category_sort_added_oldest
        CategorySortMode.DATE_MODIFIED_NEWEST -> R.string.library_category_sort_modified_newest
    }
