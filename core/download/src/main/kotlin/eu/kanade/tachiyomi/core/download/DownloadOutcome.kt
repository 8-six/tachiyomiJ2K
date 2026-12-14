package eu.kanade.tachiyomi.core.download

sealed interface DownloadOutcome {
    data class Downloaded(
        val artifact: ChapterArtifact,
    ) : DownloadOutcome

    data class Failed(
        val reason: String,
    ) : DownloadOutcome

    data object Paused : DownloadOutcome
}
