package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions

const val ENTRY_SUGGESTIONS_TAG = "entry_suggestions"
const val ENTRY_SUGGESTIONS_RETRY_TAG = "entry_suggestions_retry"
const val ENTRY_SUGGESTIONS_ALL_TAG = "entry_suggestions_all"
const val ENTRY_RELATIONS_TAG = "entry_relations"

internal val SuggestionCardWidth = 104.dp
internal val SuggestionRowHeight = 196.dp
private val RowEdge = 16.dp

/**
 * J2K's suggestions row under the header: a carousel of suggested works, a spinner while it searches, and a retry
 * when the first search failed. Its arrow opens every suggestion on a screen of their own. Nothing is drawn while
 * there is nothing to show.
 */
@Composable
fun EntrySuggestionsRow(
    suggestions: EntrySuggestions,
    onClick: (EntrySuggestion) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onShowAll: () -> Unit = {},
) {
    if (suggestions.status == EntrySuggestions.Status.HIDDEN) return

    Column(modifier = modifier.fillMaxWidth().testTag(ENTRY_SUGGESTIONS_TAG)) {
        SuggestionsHeading(
            text = stringResource(R.string.entry_suggestions),
            onShowAll = onShowAll.takeIf { suggestions.status == EntrySuggestions.Status.LOADED },
        )

        // The search, its failure and its cards take the same room, so the chapters under them don't move.
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = SuggestionRowHeight)) {
            when (suggestions.status) {
                EntrySuggestions.Status.PENDING -> {}

                EntrySuggestions.Status.EMPTY -> {
                    Text(
                        text = stringResource(R.string.entry_suggestions_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = RowEdge),
                    )
                }

                EntrySuggestions.Status.LOADING -> {
                    TachiLoadingIndicator(modifier = Modifier.align(Alignment.Center))
                }

                EntrySuggestions.Status.FAILED -> {
                    FailedSuggestions(onRetry = onRetry)
                }

                EntrySuggestions.Status.LOADED, EntrySuggestions.Status.HIDDEN -> {
                    SuggestionCards(cards = SuggestionCardItems(suggestions.items), onClick = onClick)
                }
            }
        }
    }
}

/** J2K's related row: the trackers' sequels, prequels and other related works, each labelled with its relation. */
@Composable
fun EntryRelationsRow(
    suggestions: EntrySuggestions,
    onClick: (EntrySuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (suggestions.relations.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth().testTag(ENTRY_RELATIONS_TAG)) {
        SuggestionsHeading(text = stringResource(R.string.entry_related), onShowAll = null)
        SuggestionCards(cards = SuggestionCardItems(suggestions.relations), onClick = onClick)
    }
}

@Composable
private fun SuggestionsHeading(
    text: String,
    onShowAll: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = TachiTokens.TouchTarget).padding(start = RowEdge, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )

        if (onShowAll != null) {
            TachiTooltip(label = stringResource(R.string.entry_suggestions_show_all)) {
                TachiIconButton(onClick = onShowAll, modifier = Modifier.testTag(ENTRY_SUGGESTIONS_ALL_TAG)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.entry_suggestions_show_all),
                    )
                }
            }
        }
    }
}

@Composable
private fun FailedSuggestions(onRetry: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = RowEdge)) {
        Text(
            text = stringResource(R.string.entry_suggestions_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TachiTextButton(onClick = onRetry, modifier = Modifier.testTag(ENTRY_SUGGESTIONS_RETRY_TAG)) {
            Text(stringResource(R.string.entry_suggestions_retry))
        }
    }
}

@Composable
internal fun SuggestionCards(
    cards: SuggestionCardItems,
    onClick: (EntrySuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = RowEdge),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(cards.items, key = { item -> item.id }) { item ->
            SuggestionCard(item = item, onClick = { onClick(item) }, modifier = Modifier.width(SuggestionCardWidth))
        }
    }
}
