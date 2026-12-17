package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadWorkGroup
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent

/** The work title above its chapters, with the series actions of J2K's download header. */
@Composable
internal fun DownloadWorkHeader(
    group: DownloadWorkGroup,
    kind: DownloadSectionKind,
    onEvent: (DownloadsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = DownloadWorkAction.forSection(kind)

    Row(
        modifier =
            modifier
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = TachiTokens.ListHorizontalMargin, end = TachiTokens.Spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = group.sourceName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (actions.isNotEmpty()) {
            DownloadOverflowMenu(
                count = actions.size,
                label = { index -> actions[index].label },
                contentDescription = stringResource(R.string.downloads_work_actions, group.title),
                onSelect = { index -> onEvent(actions[index].event(group.key)) },
            )
        }
    }
}
