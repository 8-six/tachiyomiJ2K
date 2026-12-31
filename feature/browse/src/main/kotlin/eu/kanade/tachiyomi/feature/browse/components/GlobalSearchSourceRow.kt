package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.FilterApplyResult
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRow
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRowStatus

/** The tag of a source's row. */
fun globalSearchRowTag(sourceId: Long): String = "global_search_row_$sourceId"

/** The tag of the button that opens a source's own search. */
fun globalSearchOpenTag(sourceId: Long): String = "global_search_open_$sourceId"

/** J2K's `GlobalSearchHolder`: the source's name, then its covers, its progress, or why it has none. */
@Suppress("LongParameterList") // The row, its icon and what a pick changes in it.
@Composable
internal fun GlobalSearchSourceRow(
    row: GlobalSearchRow,
    iconUrl: String?,
    actions: GlobalSearchRowActions,
    modifier: Modifier = Modifier,
    isDuplicate: (CatalogEntry) -> Boolean = { false },
    pick: GlobalSearchPick? = null,
) {
    Column(modifier = modifier.fillMaxWidth().testTag(globalSearchRowTag(row.source.id))) {
        RowTitle(row = row, iconUrl = iconUrl, onClick = { actions.onOpenSource(row) })

        when (val status = row.status) {
            GlobalSearchRowStatus.Loading -> {
                AwaitedCoverShelf(label = stringResource(R.string.global_search_searching))
            }

            is GlobalSearchRowStatus.Results -> {
                CoverShelf(entries = status.entries) { entry, place ->
                    ResultTile(
                        entry = entry,
                        actions = actions,
                        isDuplicate = isDuplicate(entry),
                        pick = pick,
                        modifier = place,
                    )
                }
            }

            GlobalSearchRowStatus.Empty -> {
                ShelfMessage(text = stringResource(R.string.source_no_results))
            }

            GlobalSearchRowStatus.Skipped -> {
                ShelfMessage(text = stringResource(R.string.global_search_no_filters))
            }

            is GlobalSearchRowStatus.Failed -> {
                RowFailure(row = row, failed = status, actions = actions)
            }
        }
    }
}

@Composable
private fun ResultTile(
    entry: CatalogEntry,
    actions: GlobalSearchRowActions,
    isDuplicate: Boolean,
    pick: GlobalSearchPick?,
    modifier: Modifier = Modifier,
) {
    val isPicked = pick != null && entry.item.key in pick.picked
    val isBase = pick != null && entry.item.key == pick.base
    val isMerged = isBase || pick?.merged.orEmpty().contains(entry.item.key)

    Box(modifier = modifier) {
        SourceGridItem(
            // The merge's own badge says it; two of them do not fit on a cover.
            entry = if (isMerged) entry.copy(isInLibrary = false) else entry,
            display = ShelfDisplay,
            onClick = actions.onClick,
            onLongClick = actions.onLongClick,
            modifier =
                Modifier
                    .testTag(sourceEntryTag(entry.item.key.path))
                    .pickSemantics(isPicking = pick != null, isPicked = isPicked || isMerged),
            isDuplicate = !isMerged && isDuplicate,
            titleLines = SHELF_TITLE_LINES,
        )
        PickMark(isPicked = isPicked, isMerged = isMerged, isBase = isBase)
    }
}

// Outside a pick the tile opens its work, so it has no state to say.
private fun Modifier.pickSemantics(
    isPicking: Boolean,
    isPicked: Boolean,
): Modifier = if (isPicking) semantics { selected = isPicked } else this

@Composable
private fun RowTitle(
    row: GlobalSearchRow,
    iconUrl: String?,
    onClick: () -> Unit,
) {
    val source = row.source
    val language = if (source.isLocal) null else languageTitle(source.language)
    val openLabel = stringResource(R.string.global_search_open_source, source.name)
    val filterNote =
        when (row.filterResult) {
            FilterApplyResult.SOME -> stringResource(R.string.source_some_filters)
            FilterApplyResult.NONE -> stringResource(R.string.global_search_no_filters)
            FilterApplyResult.ALL, null -> null
        }

    TachiCompactRow(
        title = source.name,
        summary = listOfNotNull(language, filterNote).joinToString(separator = NOTE_SEPARATOR),
        icon = { SourceRowIcon(source = source, url = iconUrl) },
        iconEdge = TachiTokens.CardMargin,
        modifier =
            Modifier
                .testTag(globalSearchOpenTag(source.id))
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick),
    ) {
        RowChevron()
    }
}

@Composable
private fun RowFailure(
    row: GlobalSearchRow,
    failed: GlobalSearchRowStatus.Failed,
    actions: GlobalSearchRowActions,
) {
    val issue = failed.webIssue

    ShelfFailure(
        sourceId = row.source.id,
        text =
            when {
                issue != null -> stringResource(issue.message)
                failed.message.isBlank() -> stringResource(R.string.global_search_failed)
                else -> stringResource(R.string.global_search_failed_message, failed.message)
            },
        onRetry = { actions.onRetry(row.source.id) },
        onOpenWebView = row.webUrl?.let { { actions.onOpenWebView(row) } },
    )
}
