package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions

const val ENTRY_SUGGESTIONS_TAG = "entry_suggestions"
const val ENTRY_SUGGESTIONS_RETRY_TAG = "entry_suggestions_retry"

private val CardWidth = 104.dp
private val RowHeight = 196.dp
private const val COVER_RATIO = 2f / 3f
private const val TITLE_LINES = 2

/**
 * J2K's suggestions row under the header: a carousel of the source's works, a spinner while it searches, and a retry
 * when the first search failed. Nothing is drawn while there is nothing to show.
 */
@Composable
fun EntrySuggestionsRow(
    suggestions: EntrySuggestions,
    onClick: (EntrySuggestion) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (suggestions.status == EntrySuggestions.Status.HIDDEN) return

    Column(modifier = modifier.fillMaxWidth().testTag(ENTRY_SUGGESTIONS_TAG)) {
        Text(
            text = stringResource(R.string.entry_suggestions),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        when (suggestions.status) {
            EntrySuggestions.Status.LOADING -> {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = RowHeight), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            EntrySuggestions.Status.FAILED -> {
                FailedSuggestions(onRetry = onRetry)
            }

            EntrySuggestions.Status.LOADED, EntrySuggestions.Status.HIDDEN -> {
                SuggestionCards(suggestions = suggestions, onClick = onClick)
            }
        }
    }
}

@Composable
private fun FailedSuggestions(onRetry: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = stringResource(R.string.entry_suggestions_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onRetry, modifier = Modifier.testTag(ENTRY_SUGGESTIONS_RETRY_TAG)) {
            Text(stringResource(R.string.entry_suggestions_retry))
        }
    }
}

@Composable
private fun SuggestionCards(
    suggestions: EntrySuggestions,
    onClick: (EntrySuggestion) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(suggestions.items, key = { item -> "${item.key.sourceId}:${item.key.path}" }) { item ->
            SuggestionCard(item = item, onClick = { onClick(item) })
        }
    }
}

@Composable
private fun SuggestionCard(
    item: EntrySuggestion,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .width(CardWidth)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(bottom = 4.dp),
    ) {
        CoverImage(
            model = item.thumbnailUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(COVER_RATIO),
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
