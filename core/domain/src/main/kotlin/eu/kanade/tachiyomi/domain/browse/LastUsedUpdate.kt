package eu.kanade.tachiyomi.domain.browse

/** New values for `last_catalogue_source` and `last_used_sources` after a source was opened. */
data class LastUsedUpdate(
    val lastSourceId: Long,
    val lastUsedSources: Set<String>,
)
