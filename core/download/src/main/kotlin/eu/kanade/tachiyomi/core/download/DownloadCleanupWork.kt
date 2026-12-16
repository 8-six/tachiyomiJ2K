package eu.kanade.tachiyomi.core.download

data class DownloadCleanupWork(
    val work: DownloadWork,
    val isFavorite: Boolean = false,
    // Every chapter of the work, so cleanup also finds indexed directories with no chapter match.
    val chapters: List<DownloadCleanupChapter> = emptyList(),
)
