package eu.kanade.tachiyomi.domain.library

sealed interface LibraryDownloadBadge {
    data object Hidden : LibraryDownloadBadge

    data object Local : LibraryDownloadBadge

    data class Count(
        val count: Int,
    ) : LibraryDownloadBadge
}
