package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiRowStyle
import eu.kanade.tachiyomi.feature.downloads.state.DownloadFolderSize

/** A work folder with its source and size; the whole row toggles its checkbox. */
@Composable
internal fun StorageFolderRow(
    folder: DownloadFolderSize,
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCheckRow(
        isChecked = isSelected,
        onCheckedChange = { onToggle() },
        modifier = modifier,
        style =
            TachiRowStyle(
                edge = TachiTokens.ListHorizontalMargin,
                gap = 0.dp,
                minHeight = LocalTachiSpacing.current.rowHeight,
                vertical = LocalTachiSpacing.current.extraSmall,
            ),
    ) {
        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(
                text = folder.workName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = folder.sourceName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Text(text = storageSize(folder.bytes), style = MaterialTheme.typography.bodyMedium)
    }
}
