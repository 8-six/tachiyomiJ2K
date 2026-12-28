package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Progress of a backup import, then its result with a Dismiss button. */
@Composable
internal fun LibraryImportStatusBar(
    status: LibraryImportStatus,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (status) {
        LibraryImportStatus.Idle -> {}

        LibraryImportStatus.Running -> {
            TachiLinearProgress(modifier = modifier.fillMaxWidth())
        }

        is LibraryImportStatus.Done -> {
            StatusMessage(
                text =
                    stringResource(
                        R.string.library_import_done,
                        pluralStringResource(
                            id = R.plurals.library_entries,
                            count = status.works,
                            formatArgs = arrayOf<Any>(status.works),
                        ),
                        pluralStringResource(
                            id = R.plurals.library_chapters,
                            count = status.chapters,
                            formatArgs = arrayOf<Any>(status.chapters),
                        ),
                        status.skipped,
                    ),
                onDismiss = onDismiss,
                modifier = modifier,
            )
        }

        is LibraryImportStatus.Failed -> {
            StatusMessage(
                text = stringResource(R.string.library_import_failed, status.reason),
                onDismiss = onDismiss,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun StatusMessage(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier = modifier,
        trailingContent = {
            TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_dismiss)) }
        },
    ) {
        Text(text)
    }
}
