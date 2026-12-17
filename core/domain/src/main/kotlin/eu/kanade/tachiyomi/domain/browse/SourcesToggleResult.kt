package eu.kanade.tachiyomi.domain.browse

/** [count] is the number of sources the action covered, for J2K's "Enabled/Disabled n sources" snackbar. */
data class SourcesToggleResult(
    val hiddenIds: Set<String>,
    val count: Int,
)
