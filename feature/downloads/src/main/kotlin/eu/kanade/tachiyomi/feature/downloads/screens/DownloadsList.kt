package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.components.DownloadChapterRow
import eu.kanade.tachiyomi.feature.downloads.components.DownloadSectionHeader
import eu.kanade.tachiyomi.feature.downloads.components.DownloadSwipeTutorial
import eu.kanade.tachiyomi.feature.downloads.components.DownloadWorkHeader
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSection
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsUiState

const val DOWNLOADS_LIST_TAG = "downloads_list"

// Room under the last row for the pause button.
private val FabClearance = 88.dp

@Composable
internal fun DownloadsList(
    state: DownloadsUiState,
    onEvent: (DownloadsEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.testTag(DOWNLOADS_LIST_TAG),
        contentPadding = contentPadding,
    ) {
        if (state.isPaused && state.hasPending) {
            item(key = "paused") {
                Text(
                    text = stringResource(R.string.downloads_paused),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = 8.dp),
                )
            }
        }

        if (state.isSwipeTutorialShown) {
            item(key = "tutorial") {
                DownloadSwipeTutorial(onDismiss = { onEvent(DownloadsEvent.SwipeTutorialDismissed) })
            }
        }

        for (section in state.sections) {
            section(section = section, onEvent = onEvent)
        }

        item(key = "fab-clearance") { Spacer(Modifier.height(FabClearance)) }
    }
}

private fun LazyListScope.section(
    section: DownloadSection,
    onEvent: (DownloadsEvent) -> Unit,
) {
    val kind = section.kind

    item(key = "section-$kind", contentType = "section") {
        DownloadSectionHeader(kind = kind, count = section.count)
    }

    for (group in section.groups) {
        item(key = "group-$kind-${group.key.sourceId}-${group.key.workPath}", contentType = "group") {
            DownloadWorkHeader(group = group, kind = kind, onEvent = onEvent)
        }

        items(
            items = group.items,
            key = { item -> "item-${item.key.sourceId}-${item.key.workPath}-${item.key.chapterPath}" },
            contentType = { "chapter" },
        ) { item ->
            if (kind == DownloadSectionKind.COMPLETED) {
                DownloadChapterRow(item = item, kind = kind, onEvent = onEvent)
            } else {
                SwipeableDownloadRow(item = item, kind = kind, onEvent = onEvent)
            }
        }
    }
}
