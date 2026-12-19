package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** The work the suggestions screen is opened for; [sourceName] is null when its source is not installed. */
data class SuggestionsRequest(
    val key: WorkKey,
    val title: String,
    val sourceName: String?,
)
