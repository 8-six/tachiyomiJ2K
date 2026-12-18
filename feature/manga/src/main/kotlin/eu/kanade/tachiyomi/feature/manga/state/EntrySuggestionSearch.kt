package eu.kanade.tachiyomi.feature.manga.state

/** The work's own source and the device's connection, as the suggestions row needs them. */
interface EntrySuggestionSearch {
    /** The first page of [query] in [sourceId]; null when the source is missing or is the local one. */
    suspend fun search(
        sourceId: Long,
        query: String,
    ): List<EntrySuggestion>?

    /** Whether searching may use the network now: only on an unmetered one when [isUnmeteredOnly]. */
    fun isNetworkAllowed(isUnmeteredOnly: Boolean): Boolean
}
