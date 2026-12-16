package eu.kanade.tachiyomi.domain.library

data class LibraryGroup(
    val key: LibraryGroupKey,
    val entries: List<LibraryEntry>,
) {
    val unreadCount: Int get() = entries.sumOf { entry -> entry.unreadCount }
}
