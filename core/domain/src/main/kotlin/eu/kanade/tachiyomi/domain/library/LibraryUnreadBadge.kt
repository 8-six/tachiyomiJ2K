package eu.kanade.tachiyomi.domain.library

sealed interface LibraryUnreadBadge {
    data object Hidden : LibraryUnreadBadge

    data object Dot : LibraryUnreadBadge

    data class Count(
        val count: Int,
    ) : LibraryUnreadBadge
}
