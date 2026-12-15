package eu.kanade.tachiyomi.core.download

sealed interface OfflineReadFailure {
    data class NotFound(
        val target: DownloadTarget,
    ) : OfflineReadFailure

    data class Incomplete(
        val reason: String,
    ) : OfflineReadFailure

    data class PageMissing(
        val name: String,
    ) : OfflineReadFailure
}
