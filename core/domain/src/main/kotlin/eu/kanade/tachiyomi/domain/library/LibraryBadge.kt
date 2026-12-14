package eu.kanade.tachiyomi.domain.library

data class LibraryBadge(
    val unread: LibraryUnreadBadge,
    val download: LibraryDownloadBadge,
    val languageTag: String?,
)
