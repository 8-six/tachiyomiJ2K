package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions

const val ENTRY_SUGGESTIONS_TAG = "entry_suggestions"
const val ENTRY_SUGGESTIONS_RETRY_TAG = "entry_suggestions_retry"
const val ENTRY_SUGGESTIONS_ALL_TAG = "entry_suggestions_all"

internal val SuggestionCardWidth = 104.dp
private val FailedCardWidth = 208.dp
internal val SuggestionRowHeight = 196.dp
internal val SuggestionRowEdge = 16.dp
internal val SuggestionCardGap = 8.dp

/**
 * J2K's related and suggestions rows as one carousel under the header: the trackers' sequels, prequels and other
 * related works, each labelled with its relation, then the suggested works. Placeholders shaped like the cards show
 * while it searches, and a retry when the first search failed. Its arrow opens every suggestion on a screen of their
 * own. With neither related nor suggested works the row folds away.
 */
@Composable
fun EntrySuggestionsRow(
    suggestions: EntrySuggestions,
    onClick: (EntrySuggestion) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onShowAll: () -> Unit = {},
) {
    // The row folds with what it last showed.
    var shown by remember { mutableStateOf(suggestions) }

    if (suggestions.isShown) shown = suggestions

    AnimatedVisibility(
        visible = suggestions.isShown,
        enter = EnterTransition.None,
        exit =
            if (LocalReduceMotion.current) {
                ExitTransition.None
            } else {
                shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut()
            },
    ) {
        Column(modifier = modifier.fillMaxWidth().testTag(ENTRY_SUGGESTIONS_TAG)) {
            val isLoaded = shown.status == EntrySuggestions.Status.LOADED
            val isRelatedOnly = shown.status == EntrySuggestions.Status.HIDDEN

            SuggestionsHeading(
                text = stringResource(if (isRelatedOnly) R.string.entry_related else R.string.entry_suggestions),
                onShowAll = onShowAll.takeIf { isLoaded },
            )

            // The search, its failure and its cards take the same room, so the chapters under them don't move.
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = SuggestionRowHeight)) {
                RowBody(suggestions = shown, onClick = onClick, onRetry = onRetry)
            }
        }
    }
}

@Composable
private fun RowBody(
    suggestions: EntrySuggestions,
    onClick: (EntrySuggestion) -> Unit,
    onRetry: () -> Unit,
) {
    val hasRelations = suggestions.relations.isNotEmpty()
    val isFailed = suggestions.status == EntrySuggestions.Status.FAILED

    when {
        hasRelations || suggestions.status == EntrySuggestions.Status.LOADED -> {
            // A new row starts at its first card, where relations that came after the suggestions are.
            key(hasRelations) {
                SuggestionCards(
                    cards = SuggestionCardItems(suggestions.cards),
                    onClick = onClick,
                    modifier = Modifier.tachiFadeIn(Unit),
                    onRetry = onRetry.takeIf { isFailed },
                )
            }
        }

        isFailed -> {
            FailedSuggestions(onRetry = onRetry, modifier = Modifier.padding(horizontal = scaled(SuggestionRowEdge)))
        }

        else -> {
            SuggestionCardsSkeleton()
        }
    }
}

private val EntrySuggestions.isShown: Boolean
    get() = status != EntrySuggestions.Status.HIDDEN || relations.isNotEmpty()

// A tracker can both relate a work and suggest it.
private val EntrySuggestions.cards: List<EntrySuggestion>
    get() = (relations + items).distinctBy { item -> item.id }

@Composable
private fun SuggestionsHeading(
    text: String,
    onShowAll: (() -> Unit)?,
) {
    EntrySectionHeading(text = text, isMajor = true) {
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
private fun FailedSuggestions(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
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
    /** Set when the suggestions that would follow the cards could not be found. */
    onRetry: (() -> Unit)? = null,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = scaled(SuggestionRowEdge)),
        horizontalArrangement = Arrangement.spacedBy(scaled(SuggestionCardGap)),
    ) {
        items(cards.items, key = { item -> item.id }) { item ->
            SuggestionCard(item = item, onClick = { onClick(item) }, modifier = Modifier.width(SuggestionCardWidth))
        }

        if (onRetry != null) {
            item(key = "retry") { FailedSuggestions(onRetry = onRetry, modifier = Modifier.width(FailedCardWidth)) }
        }
    }
}
