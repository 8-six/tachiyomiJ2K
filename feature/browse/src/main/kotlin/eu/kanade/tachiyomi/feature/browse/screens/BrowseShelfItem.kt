package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.AwaitedCoverShelf
import eu.kanade.tachiyomi.feature.browse.components.CoverShelf
import eu.kanade.tachiyomi.feature.browse.components.RowChevron
import eu.kanade.tachiyomi.feature.browse.components.SHELF_TITLE_LINES
import eu.kanade.tachiyomi.feature.browse.components.ShelfDisplay
import eu.kanade.tachiyomi.feature.browse.components.ShelfFailure
import eu.kanade.tachiyomi.feature.browse.components.ShelfMessage
import eu.kanade.tachiyomi.feature.browse.components.SourceGridItem
import eu.kanade.tachiyomi.feature.browse.components.SourceRowIcon
import eu.kanade.tachiyomi.feature.browse.components.message
import eu.kanade.tachiyomi.feature.browse.components.sourceEntryTag
import eu.kanade.tachiyomi.feature.browse.components.sourceName
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseShelf
import eu.kanade.tachiyomi.feature.browse.state.WorkEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

private val ShelfGap = 8.dp

/**
 * A pinned source: its name, which opens the works shown, over their covers. A source without latest works shows its
 * popular ones. [shelf] is null until the source is asked.
 */
@Composable
internal fun BrowseShelfItem(
    row: BrowseSourceRow,
    shelf: BrowseShelf?,
    iconUrl: String?,
    actions: BrowseListActions,
    modifier: Modifier = Modifier,
) {
    val source = row.source

    SideEffect(source.id) { actions.onEvent(BrowseEvent.ShelfShown(source.id)) }

    Column(modifier = modifier.fillMaxWidth().padding(bottom = scaled(ShelfGap))) {
        SourceMenuHost(row = row, actions = actions) { onLongClick ->
            TachiCompactRow(
                title = sourceName(source),
                summary =
                    stringResource(
                        if (source.isLatestSupported) R.string.browse_latest else R.string.source_popular,
                    ),
                icon = { SourceRowIcon(source = source, url = iconUrl) },
                iconEdge = TachiTokens.CardMargin,
                modifier =
                    Modifier
                        .testTag(browseSourceTag(source.id))
                        .combinedClickable(
                            onLongClickLabel = stringResource(UiR.string.ui_more_options),
                            onLongClick = onLongClick,
                            onClick = { actions.onOpen(source, source.isLatestSupported) },
                        ),
            ) {
                RowChevron()
            }
        }

        ShelfBody(source = source, shelf = shelf, actions = actions)
    }
}

@Composable
private fun ShelfBody(
    source: BrowseSource,
    shelf: BrowseShelf?,
    actions: BrowseListActions,
) {
    val failure = shelf?.failure

    when {
        shelf == null || shelf.isAwaited -> {
            AwaitedCoverShelf(label = stringResource(R.string.source_loading))
        }

        failure != null -> {
            ShelfFailure(
                sourceId = source.id,
                text = failure.text(),
                onRetry = { actions.onEvent(BrowseEvent.ShelfRetried(source.id)) },
                onOpenWebView = shelf.webUrl?.let { url -> { actions.onWebView(source, url) } },
            )
        }

        shelf.entries.isEmpty() -> {
            ShelfMessage(text = stringResource(R.string.source_no_results))
        }

        else -> {
            CoverShelf(entries = shelf.entries) { entry, place ->
                SourceGridItem(
                    entry = entry,
                    display = ShelfDisplay,
                    onClick = { item -> actions.onEvent(BrowseEvent.Works(WorkEvent.Clicked(item))) },
                    onLongClick = { item -> actions.onEvent(BrowseEvent.Works(WorkEvent.LongClicked(item))) },
                    modifier = place.testTag(sourceEntryTag(entry.item.key.path)),
                    isDuplicate = entry.item.key in shelf.duplicateKeys,
                    titleLines = SHELF_TITLE_LINES,
                )
            }
        }
    }
}

@Composable
private fun CatalogLoad.Failed.text(): String =
    webIssue?.let { issue -> stringResource(issue.message) }
        ?: message.ifBlank { stringResource(R.string.source_load_failed) }
