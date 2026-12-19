package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion

/** The cards of one carousel, held so Compose can skip a row whose cards did not change. */
@Immutable
internal data class SuggestionCardItems(
    val items: List<EntrySuggestion>,
)
