package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.domain.browse.local.LocalFolderStatus
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderRow

/** One added folder: its path, the volume it is on, and whether the app can still read it. */
@Composable
internal fun LocalFolderItem(
    row: LocalFolderRow,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = folderName(row)
    val isLost = row.status == LocalFolderStatus.ACCESS_LOST

    TachiListItem(
        modifier = modifier,
        colors = tachiItemColors(),
        supportingContent = {
            Text(
                text = if (isLost) stringResource(R.string.local_folders_access_lost) else volumeName(row.label),
                color = if (isLost) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_folder_24dp),
                contentDescription = null,
                tint = if (isLost) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        },
        trailingContent = {
            TachiIconButton(
                icon = Icons.Default.Delete,
                contentDescription = stringResource(R.string.local_folders_remove, name),
                onClick = onRemove,
            )
        },
    ) {
        Text(text = name)
    }
}

@Composable
@ReadOnlyComposable
private fun folderName(row: LocalFolderRow): String =
    when {
        row.label == null -> row.uri
        row.label.path.isEmpty() -> stringResource(R.string.local_folders_volume_root)
        else -> row.label.path
    }

@Composable
@ReadOnlyComposable
private fun volumeName(label: SafTreeLabel?): String =
    when {
        label == null -> ""
        label.isPrimary -> stringResource(R.string.local_folders_internal_storage)
        else -> stringResource(R.string.local_folders_volume, label.volumeId)
    }

@Preview(widthDp = 360)
@Composable
private fun LocalFolderItemPreview() {
    TachiTheme(dynamicColor = false) {
        LocalFolderItem(
            row =
                LocalFolderRow(
                    uri = "content://com.android.externalstorage.documents/tree/primary%3AManga",
                    label = SafTreeLabel(volumeId = "primary", path = "Manga"),
                    status = LocalFolderStatus.OK,
                ),
            onRemove = {},
        )
    }
}
