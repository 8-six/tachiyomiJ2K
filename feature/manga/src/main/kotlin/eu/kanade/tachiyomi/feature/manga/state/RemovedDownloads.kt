package eu.kanade.tachiyomi.feature.manga.state

/** Downloaded chapters a refresh found gone from the source, waiting for J2K's "delete or keep" answer. */
data class RemovedDownloads(
    val paths: List<String>,
    val titles: List<String>,
)
