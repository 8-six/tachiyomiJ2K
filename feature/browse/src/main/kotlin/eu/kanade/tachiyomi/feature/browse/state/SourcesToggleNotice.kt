package eu.kanade.tachiyomi.feature.browse.state

/** J2K's "Enabled n sources" or "Disabled n sources" after enable or disable all. */
data class SourcesToggleNotice(
    val isEnabled: Boolean,
    val count: Int,
)
