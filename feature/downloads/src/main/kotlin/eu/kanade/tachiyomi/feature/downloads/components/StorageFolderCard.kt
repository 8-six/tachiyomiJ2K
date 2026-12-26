package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsFolder

const val STORAGE_CHANGE_FOLDER_TAG = "storage_change_folder"

/**
 * The folder new downloads go to, the button that opens the system folder picker, and the total size, which is not
 * known while the folder [isMissing].
 */
@Suppress("LongParameterList") // What is said of the folder and its two actions.
@Composable
internal fun StorageFolderCard(
    folder: DownloadsFolder,
    totalText: String?,
    isMissing: Boolean,
    onChangeFolder: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .tachiCardRow(isFirst = true, isLast = true)
                .fillMaxWidth()
                .padding(TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(TachiTokens.ListHorizontalMargin),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_folder_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(scaled(8.dp))) {
            FolderText(folder = folder)

            if (folder.isRestartNeeded) {
                Text(
                    text = stringResource(R.string.storage_restart_needed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                TachiFilledButton(onClick = onRestart) { Text(text = stringResource(R.string.storage_restart)) }
            }

            if (isMissing && !folder.isRestartNeeded) {
                Text(
                    text = stringResource(R.string.storage_folder_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            totalText?.let { text -> Text(text = text, style = MaterialTheme.typography.bodyMedium) }

            TachiOutlinedButton(
                onClick = onChangeFolder,
                modifier = Modifier.testTag(STORAGE_CHANGE_FOLDER_TAG),
            ) {
                Text(text = stringResource(R.string.storage_change_folder))
            }
        }
    }
}

@Composable
private fun FolderText(folder: DownloadsFolder) {
    Column {
        Text(text = stringResource(R.string.storage_folder), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = folder.path ?: stringResource(R.string.storage_folder_internal),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
