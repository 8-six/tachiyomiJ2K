package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind

@Composable
internal fun DownloadSectionHeader(
    kind: DownloadSectionKind,
    count: Int,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false,
) {
    TachiSectionTitle(
        title = stringResource(R.string.downloads_section_count, stringResource(kind.label()), count),
        modifier = modifier,
        isFirst = isFirst,
    )
}

private fun DownloadSectionKind.label(): Int =
    when (this) {
        DownloadSectionKind.DOWNLOADING -> R.string.downloads_section_downloading
        DownloadSectionKind.QUEUED -> R.string.downloads_section_queued
        DownloadSectionKind.ERROR -> R.string.downloads_section_error
        DownloadSectionKind.COMPLETED -> R.string.downloads_section_completed
    }
