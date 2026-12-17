package eu.kanade.tachiyomi.feature.manga.state

/** An address the screen shares or opens once, then reports with [EntryWorkEvent.LinkHandled]. */
data class EntryLink(
    val url: String,
    val isShare: Boolean,
)
