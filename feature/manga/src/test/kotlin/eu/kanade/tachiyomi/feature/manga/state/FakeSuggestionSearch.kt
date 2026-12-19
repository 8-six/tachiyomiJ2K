package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** A source whose search answers from [results] by query, failing for the queries in [failing]. */
internal class FakeSuggestionSearch : EntrySuggestionSearch {
    val queries = mutableListOf<String>()
    val results = mutableMapOf<String, List<EntrySuggestion>>()
    val failing = mutableSetOf<String>()
    var isSourceMissing = false
    var isOnline = true
    var isUnmetered = true

    override suspend fun search(
        sourceId: Long,
        query: String,
    ): List<EntrySuggestion>? {
        queries += query

        if (query in failing) error("HTTP 429")

        return if (isSourceMissing) null else results[query].orEmpty()
    }

    override fun isNetworkAllowed(isUnmeteredOnly: Boolean): Boolean = isOnline && (isUnmetered || !isUnmeteredOnly)

    companion object {
        fun suggestion(
            path: String,
            sourceId: Long = 1L,
        ): EntrySuggestion =
            EntrySuggestion(
                title = "Work $path",
                target =
                    EntrySuggestionTarget
                        .Work(key = WorkKey(sourceId = sourceId, path = path), kind = MediaKind.MANGA),
                thumbnailUrl = "cover:/$path",
            )
    }
}
