package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.BrowsedWork
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository

/** Like a browse result, a source's work is stored before its details screen reads it. */
internal suspend fun LibraryEditingRepository.storeSuggestion(
    suggestion: EntrySuggestion,
    target: EntrySuggestionTarget.Work,
) {
    storeBrowsedWorks(
        listOf(
            BrowsedWork(
                key = target.key,
                title = suggestion.title,
                kind = target.kind,
                thumbnailUrl = suggestion.thumbnailUrl,
                memo = suggestion.memo,
            ),
        ),
    )
}
