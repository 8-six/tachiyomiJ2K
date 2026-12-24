package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsFolder

const val STORAGE_CHANGE_FOLDER_TAG = "storage_change_folder"

/** The folder new downloads go to, the button that opens the system folder picker, and the total size. */
@Composable
internal fun StorageFolderCard(
    folder: DownloadsFolder,
    totalText: String,
    onChangeFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StorageFolderLine(folder = folder)

            if (folder.isRestartNeeded) {
                Text(
                    text = stringResource(R.string.storage_restart_needed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            Text(text = totalText, style = MaterialTheme.typography.bodyMedium)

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
private fun StorageFolderLine(
    folder: DownloadsFolder,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_folder_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.storage_folder), style = MaterialTheme.typography.titleSmall)
            Text(
                text = folder.path ?: stringResource(R.string.storage_folder_internal),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
