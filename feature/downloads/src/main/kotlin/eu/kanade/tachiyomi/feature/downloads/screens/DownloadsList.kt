package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.components.DownloadChapterRow
import eu.kanade.tachiyomi.feature.downloads.components.DownloadSectionHeader
import eu.kanade.tachiyomi.feature.downloads.components.DownloadSourceHeader
import eu.kanade.tachiyomi.feature.downloads.components.DownloadSwipeTutorial
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSection
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSourceGroup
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
    val listState = rememberLazyListState()
    val reorder = remember(listState) { DownloadReorderState(listState) }

    DownloadAutoScroll(reorder = reorder, listState = listState)

    LazyColumn(
        modifier = modifier.testTag(DOWNLOADS_LIST_TAG),
        state = listState,
        contentPadding = contentPadding,
    ) {
        queueNotice(state)?.let { notice ->
            item(key = "notice") {
                Text(
                    text = stringResource(notice),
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
            section(section = section, reorder = reorder, onEvent = onEvent)
        }

        item(key = "fab-clearance") { Spacer(Modifier.height(FabClearance)) }
    }
}

private fun LazyListScope.section(
    section: DownloadSection,
    reorder: DownloadReorderState,
    onEvent: (DownloadsEvent) -> Unit,
) {
    val kind = section.kind

    item(key = "section-$kind", contentType = "section") {
        DownloadSectionHeader(kind = kind, count = section.count)
    }

    if (kind == DownloadSectionKind.QUEUED) {
        queuedSources(section = section, reorder = reorder, onEvent = onEvent)
    } else {
        for (source in section.sources) {
            item(key = "source-$kind-${source.sourceId}", contentType = "source") {
                DownloadSourceHeader(source = source)
            }

            items(items = source.items, key = { item -> item.rowKey() }, contentType = { "chapter" }) { item ->
                if (kind == DownloadSectionKind.COMPLETED) {
                    DownloadChapterRow(item = item, kind = kind, onEvent = onEvent)
                } else {
                    SwipeableDownloadRow(item = item, kind = kind, onEvent = onEvent)
                }
            }
        }
    }
}

// Why nothing is moving, while chapters wait: the user's pause says more than the missing Wi-Fi.
private fun queueNotice(state: DownloadsUiState): Int? =
    when {
        !state.hasPending -> null
        state.isPaused -> R.string.downloads_paused
        state.isWaitingForWifi -> R.string.downloads_no_wifi
        else -> null
    }

// Only waiting chapters have an order to change. The chapters fold away while a source is dragged, as in J2K.
private fun LazyListScope.queuedSources(
    section: DownloadSection,
    reorder: DownloadReorderState,
    onEvent: (DownloadsEvent) -> Unit,
) {
    val sources = reorder.arranged(section.sources) { source -> source.rowKey() }
    val isSourceDragged = sources.any { source -> source.rowKey() == reorder.draggedKey }

    for (source in sources) {
        item(key = source.rowKey(), contentType = "source") {
            QueuedSourceHeader(source = source, section = section, reorder = reorder, onEvent = onEvent)
        }

        if (!isSourceDragged) {
            val chapters = reorder.arranged(source.items) { item -> item.rowKey() }

            items(items = chapters, key = { item -> item.rowKey() }, contentType = { "chapter" }) { item ->
                QueuedChapterRow(item = item, source = source, reorder = reorder, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun LazyItemScope.QueuedSourceHeader(
    source: DownloadSourceGroup,
    section: DownloadSection,
    reorder: DownloadReorderState,
    onEvent: (DownloadsEvent) -> Unit,
) {
    val sources = section.sources
    val row =
        remember(source.sourceId, sources) {
            DownloadReorderRow(key = source.rowKey(), siblings = sources.map { sibling -> sibling.rowKey() })
        }

    val labels = downloadMoveLabels()
    val onReorder: (List<String>) -> Unit = { order ->
        val items = sources.sortedBy { sibling -> order.indexOf(sibling.rowKey()) }.flatMap { sibling -> sibling.items }

        onEvent(DownloadsEvent.Rearranged(items.map { item -> item.key }))
    }

    if (sources.size == 1) {
        DownloadSourceHeader(source = source, modifier = Modifier.animateItem())
    } else {
        DownloadSourceHeader(
            source = source,
            modifier =
                Modifier
                    .downloadPlacement(rowKey = row.key, reorder = reorder, settled = Modifier.animateItem())
                    .background(MaterialTheme.colorScheme.surface)
                    .downloadMoveActions(row = row, labels = labels, onReorder = onReorder),
            handle = {
                DownloadDragHandle(row = row, reorder = reorder, onReorder = onReorder)
            },
        )
    }
}

@Composable
private fun LazyItemScope.QueuedChapterRow(
    item: DownloadItem,
    source: DownloadSourceGroup,
    reorder: DownloadReorderState,
    onEvent: (DownloadsEvent) -> Unit,
) {
    val chapters = source.items
    val row =
        remember(item.key, chapters) {
            DownloadReorderRow(key = item.rowKey(), siblings = chapters.map { sibling -> sibling.rowKey() })
        }

    val labels = downloadMoveLabels()
    val onReorder: (List<String>) -> Unit = { order ->
        val keys = chapters.associate { sibling -> sibling.rowKey() to sibling.key }

        onEvent(DownloadsEvent.Rearranged(order.mapNotNull { rowKey -> keys[rowKey] }))
    }

    SwipeableDownloadRow(
        item = item,
        kind = DownloadSectionKind.QUEUED,
        onEvent = onEvent,
        modifier =
            Modifier
                .downloadPlacement(rowKey = row.key, reorder = reorder, settled = Modifier.animateItem())
                .downloadMoveActions(row = row, labels = labels, onReorder = onReorder),
        handle = {
            DownloadDragHandle(row = row, reorder = reorder, onReorder = onReorder)
        },
    )
}

@Composable
@ReadOnlyComposable
private fun downloadMoveLabels(): DownloadMoveLabels =
    DownloadMoveLabels(
        up = stringResource(R.string.downloads_move_up),
        down = stringResource(R.string.downloads_move_down),
    )

private fun DownloadItem.rowKey(): String = "item-${key.sourceId}-${key.workPath}-${key.chapterPath}"

private fun DownloadSourceGroup.rowKey(): String = "source-QUEUED-$sourceId"
