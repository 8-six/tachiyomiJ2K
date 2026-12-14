package eu.kanade.tachiyomi.domain.library

data class LibraryBadgeSettings(
    val unreadMode: UnreadBadgeMode = UnreadBadgeMode.COUNT,
    val isDownloadBadgeShown: Boolean = false,
    val isLanguageBadgeShown: Boolean = false,
)
