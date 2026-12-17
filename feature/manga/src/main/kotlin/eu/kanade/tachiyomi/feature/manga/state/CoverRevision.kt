package eu.kanade.tachiyomi.feature.manga.state

/** The custom cover's revision as last read; [value] is null when the work has no custom cover. */
internal data class CoverRevision(
    val value: Long?,
)
