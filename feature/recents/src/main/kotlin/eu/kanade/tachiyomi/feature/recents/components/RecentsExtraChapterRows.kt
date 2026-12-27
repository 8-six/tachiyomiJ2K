package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.ChapterDownloadButton
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.feature.recents.R

/**
 * One folded extra chapter under a Recents row, as J2K's `recent_sub_chapter_item`: the title and a supporting
 * line, with the optional download button at the end. History adds a long press on the row to reset that chapter.
 */
@Suppress("LongParameterList") // The title, supporting line, download state and actions are separate inputs.
@Composable
internal fun RecentsExtraChapterRow(
    title: String,
    isRead: Boolean,
    subtitle: String?,
    startPadding: Dp,
    download: ChapterDownload?,
    onDownloadAction: (ChapterDownloadAction) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val clicks =
        if (onLongClick == null) {
            Modifier.clickable(onClick = onClick)
        } else {
            Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .then(clicks)
                .padding(
                    start = startPadding,
                    end = LocalTachiSpacing.current.scaled(if (download == null) RecentsRowHorizontal else 4.dp),
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = LocalTachiSpacing.current.scaled(6.dp))) {
            Text(
                text = title,
                color = recentsChapterColor(isRead),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        download?.let { shown ->
            ChapterDownloadButton(
                download = shown,
                onAction = onDownloadAction,
            )
        }
    }
}

/** The "and N more chapters" line under a folded row, in the same place in History and Updates. */
@Composable
internal fun RecentsAndMoreRow(
    hidden: Int,
    startPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Text(
        text = pluralStringResource(id = R.plurals.recents_and_more, count = hidden, hidden),
        color = MaterialTheme.colorScheme.outline,
        style = MaterialTheme.typography.bodySmall,
        modifier =
            modifier.padding(
                start = startPadding,
                top = LocalTachiSpacing.current.scaled(4.dp),
                bottom = LocalTachiSpacing.current.scaled(4.dp),
            ),
    )
}
