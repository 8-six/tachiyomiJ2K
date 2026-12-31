package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Asks before [categories] go. [strandedCount] is how many works have no other category. */
@Suppress("UnstableCollections") // The rows picked when the dialog opened.
@Composable
internal fun CategoryDeleteDialog(
    categories: List<CategoryRow>,
    strandedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(
                text =
                    categories.singleOrNull()?.let { row -> stringResource(R.string.library_delete_category, row.name) }
                        ?: pluralStringResource(
                            id = R.plurals.library_delete_categories,
                            count = categories.size,
                            categories.size,
                        ),
            )
        },
        text =
            if (strandedCount > 0) {
                {
                    Text(
                        text =
                            pluralStringResource(
                                id = R.plurals.library_works_to_default,
                                count = strandedCount,
                                strandedCount,
                            ),
                    )
                }
            } else {
                null
            },
        confirmButton = {
            TachiTextButton(onClick = onConfirm) {
                Text(text = stringResource(UiR.string.ui_delete))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}
