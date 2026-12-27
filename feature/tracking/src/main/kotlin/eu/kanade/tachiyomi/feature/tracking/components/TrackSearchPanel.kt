package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackSearchResult
import eu.kanade.tachiyomi.feature.tracking.state.TrackSearchState
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACK_SEARCH_FIELD_TAG = "track_search_field"
const val TRACK_SEARCH_RESULT_TAG = "track_search_result_"

/** J2K's tracker search: the query, then the results to pick the entry to link from. */
@Composable
internal fun TrackSearchPanel(
    search: TrackSearchState,
    serviceName: String,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = scaled(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.tracking_close_search),
                onClick = { onEvent(TrackingSheetEvent.SearchClosed) },
            )
            TachiTextField(
                value = search.query,
                onValueChange = { onEvent(TrackingSheetEvent.QueryChanged(it)) },
                placeholder = { Text(text = stringResource(R.string.tracking_search_hint, serviceName)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onEvent(TrackingSheetEvent.SearchSubmitted) }),
                modifier = Modifier.weight(1f).testTag(TRACK_SEARCH_FIELD_TAG),
            )
            TachiIconButton(
                icon = Icons.Filled.Search,
                contentDescription = stringResource(R.string.tracking_search),
                onClick = { onEvent(TrackingSheetEvent.SearchSubmitted) },
            )
        }

        SearchBody(search = search, serviceName = serviceName, onEvent = onEvent)
    }
}

@Composable
private fun SearchBody(
    search: TrackSearchState,
    serviceName: String,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    val resources = LocalResources.current

    when {
        search.isLoading -> {
            LoadingState(label = stringResource(R.string.tracking_searching))
        }

        search.error != null -> {
            ErrorState(
                title = stringResource(R.string.tracking_search_failed),
                message = resources.errorText(search.error, serviceName),
                onRetry = { onEvent(TrackingSheetEvent.SearchSubmitted) },
            )
        }

        search.results.isEmpty() -> {
            EmptyState(
                title = stringResource(R.string.tracking_no_results),
                icon = Icons.Default.Search,
            )
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = TachiTokens.CardMargin),
            ) {
                itemsIndexed(search.results, key = { index, result -> "$index:${result.url}" }) { index, result ->
                    SearchResultRow(
                        result = result,
                        isLinked = result.url == search.linkedUrl,
                        onClick = { onEvent(TrackingSheetEvent.ResultPicked(index = index, isPrivate = false)) },
                        modifier =
                            Modifier
                                .tachiCardRow(isFirst = index == 0, isLast = index == search.results.lastIndex)
                                .testTag(TRACK_SEARCH_RESULT_TAG + index),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: TrackSearchResult,
    isLinked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val details = listOf(result.publishingType, result.publishingStatus, result.startDate).filter { it.isNotBlank() }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = scaled(12.dp), vertical = scaled(8.dp)),
        horizontalArrangement = Arrangement.spacedBy(scaled(12.dp)),
    ) {
        ResultCover(url = result.coverUrl)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (isLinked) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.tracking_linked),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = scaled(4.dp)).size(20.dp),
                    )
                }
            }

            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(separator = " • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (result.summary.isNotBlank()) {
                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// A result without a cover shows a book, not the error mark of a cover that failed to load.
@Composable
private fun ResultCover(url: String) {
    val shape = MaterialTheme.shapes.small
    val coverSize = Modifier.size(TachiTokens.LargeCover)

    if (url.isBlank()) {
        Box(
            modifier =
                coverSize
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_book_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        CoverImage(model = url, contentDescription = null, shape = shape, modifier = coverSize)
    }
}
