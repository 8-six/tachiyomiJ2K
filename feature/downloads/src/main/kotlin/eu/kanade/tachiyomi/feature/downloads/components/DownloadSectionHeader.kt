package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind

@Composable
internal fun DownloadSectionHeader(
    kind: DownloadSectionKind,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(R.string.downloads_section_count, stringResource(kind.label()), count),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = TachiTokens.ListHorizontalMargin, end = TachiTokens.ListHorizontalMargin, top = 16.dp)
                .padding(bottom = 4.dp)
                .semantics { heading() },
    )
}

private fun DownloadSectionKind.label(): Int =
    when (this) {
        DownloadSectionKind.DOWNLOADING -> R.string.downloads_section_downloading
        DownloadSectionKind.QUEUED -> R.string.downloads_section_queued
        DownloadSectionKind.ERROR -> R.string.downloads_section_error
        DownloadSectionKind.COMPLETED -> R.string.downloads_section_completed
    }
