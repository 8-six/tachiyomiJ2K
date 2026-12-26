package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.cover.CoverOrigins
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.FilterApplyResult
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRow
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRowStatus
import eu.kanade.tachiyomi.feature.browse.state.SourceDisplay

/** The tag of a source's row, and of its retry button. */
fun globalSearchRowTag(sourceId: Long): String = "global_search_row_$sourceId"

fun globalSearchRetryTag(sourceId: Long): String = "global_search_retry_$sourceId"

/** The tag of the button that opens a failed source's site in the WebView. */
fun globalSearchWebViewTag(sourceId: Long): String = "global_search_webview_$sourceId"

/** The tag of the button that opens a source's own search. */
fun globalSearchOpenTag(sourceId: Long): String = "global_search_open_$sourceId"

// J2K's carousel covers are 120 dp wide, with the title on the cover.
private val CoverWidth = 120.dp
private val CoverGap = 4.dp
private val RowPadding = 16.dp
private val ProgressSize = 24.dp
private val CoverDisplay = SourceDisplay(isCompactGrid = true)

/** J2K's `GlobalSearchHolder`: the source's name, then its covers, its progress, or why it has none. */
@Composable
internal fun GlobalSearchSourceRow(
    row: GlobalSearchRow,
    actions: GlobalSearchRowActions,
    modifier: Modifier = Modifier,
    isDuplicate: (CatalogEntry) -> Boolean = { false },
    pick: GlobalSearchPick? = null,
) {
    Column(modifier = modifier.fillMaxWidth().testTag(globalSearchRowTag(row.source.id))) {
        RowTitle(row = row, onClick = { actions.onOpenSource(row) })

        when (val status = row.status) {
            GlobalSearchRowStatus.Loading -> {
                RowProgress()
            }

            is GlobalSearchRowStatus.Results -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = scaled(RowPadding) - scaled(CoverGap)),
                    horizontalArrangement = Arrangement.spacedBy(scaled(CoverGap)),
                ) {
                    items(items = status.entries, key = { entry -> entry.item.key.path }) { entry ->
                        val isPicked = pick != null && entry.item.key in pick.picked
                        val isBase = pick != null && entry.item.key == pick.base
                        val isMerged = isBase || pick?.merged.orEmpty().contains(entry.item.key)

                        Box {
                            SourceGridItem(
                                coverOrigin = CoverOrigins.GLOBAL_SEARCH,
                                // The merge's own badge says it; two of them do not fit on a cover.
                                entry = if (isMerged) entry.copy(isInLibrary = false) else entry,
                                display = CoverDisplay,
                                onClick = actions.onClick,
                                onLongClick = actions.onLongClick,
                                modifier =
                                    Modifier
                                        .width(CoverWidth)
                                        .testTag(sourceEntryTag(entry.item.key.path))
                                        .pickSemantics(isPicking = pick != null, isPicked = isPicked || isMerged),
                                isDuplicate = !isMerged && isDuplicate(entry),
                            )
                            PickMark(isPicked = isPicked, isMerged = isMerged, isBase = isBase)
                        }
                    }
                }
            }

            GlobalSearchRowStatus.Empty -> {
                RowMessage(text = stringResource(R.string.source_no_results))
            }

            GlobalSearchRowStatus.Skipped -> {
                RowMessage(text = stringResource(R.string.global_search_no_filters))
            }

            is GlobalSearchRowStatus.Failed -> {
                RowFailure(row = row, failed = status, actions = actions)
            }
        }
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

    val subtitle = listOfNotNull(language, filterNote).joinToString(separator = " • ")

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .testTag(globalSearchOpenTag(source.id))
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick)
                .padding(horizontal = scaled(RowPadding), vertical = scaled(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = source.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowProgress() {
    val label = stringResource(R.string.global_search_searching)

    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = TachiTokens.TouchTarget),
        contentAlignment = Alignment.Center,
    ) {
        TachiLoadingIndicator(
            modifier = Modifier.size(ProgressSize).semantics { contentDescription = label },
        )
    }
}

@Composable
private fun RowMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = scaled(RowPadding), vertical = scaled(8.dp)),
    )
}

// J2K offers a web source's site next to retry; a Cloudflare check or a login says why the site needs it.
@Composable
private fun RowFailure(
    row: GlobalSearchRow,
    failed: GlobalSearchRowStatus.Failed,
    actions: GlobalSearchRowActions,
) {
    val sourceId = row.source.id
    val issue = failed.webIssue
    val message =
        when {
            issue != null -> stringResource(issue.message)
            failed.message.isBlank() -> stringResource(R.string.global_search_failed)
            else -> stringResource(R.string.global_search_failed_message, failed.message)
        }

    val retry: @Composable () -> Unit = {
        TachiTextButton(
            onClick = { actions.onRetry(sourceId) },
            modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(globalSearchRetryTag(sourceId)),
        ) {
            Text(text = stringResource(R.string.source_retry))
        }
    }

    if (row.webUrl == null) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = scaled(RowPadding), end = scaled(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FailureText(text = message, modifier = Modifier.weight(1f))
            retry()
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth().padding(start = scaled(RowPadding), end = scaled(8.dp))) {
            FailureText(text = message)
            Row(modifier = Modifier.align(Alignment.End)) {
                TachiTextButton(
                    onClick = { actions.onOpenWebView(row) },
                    modifier =
                        Modifier
                            .heightIn(min = TachiTokens.TouchTarget)
                            .testTag(globalSearchWebViewTag(sourceId)),
                ) {
                    Text(text = stringResource(R.string.source_open_in_webview))
                }

                retry()
            }
        }
    }
}

@Composable
private fun FailureText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
