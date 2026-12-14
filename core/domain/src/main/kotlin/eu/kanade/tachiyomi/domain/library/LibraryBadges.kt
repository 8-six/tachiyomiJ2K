package eu.kanade.tachiyomi.domain.library

object LibraryBadges {
    fun badgeFor(
        entry: LibraryEntry,
        sorting: LibrarySorting,
        settings: LibraryBadgeSettings,
    ): LibraryBadge {
        val isTotalChaptersShown = sorting.sort == LibrarySort.TOTAL_CHAPTERS

        return LibraryBadge(
            unread = unreadBadge(entry, settings.unreadMode, isTotalChaptersShown),
            download = downloadBadge(entry, settings.isDownloadBadgeShown),
            languageTag =
                if (settings.isLanguageBadgeShown) {
                    entry.details.source.languageTag
                        ?.takeIf { it.isNotBlank() }
                } else {
                    null
                },
        )
    }

    private fun unreadBadge(
        entry: LibraryEntry,
        mode: UnreadBadgeMode,
        isTotalChaptersShown: Boolean,
    ): LibraryUnreadBadge {
        if (isTotalChaptersShown) return LibraryUnreadBadge.Count(entry.totalChapters)

        return when (mode) {
            UnreadBadgeMode.NONE -> {
                LibraryUnreadBadge.Hidden
            }

            UnreadBadgeMode.DOT -> {
                if (entry.unreadCount > 0) LibraryUnreadBadge.Dot else LibraryUnreadBadge.Hidden
            }

            UnreadBadgeMode.COUNT -> {
                if (entry.unreadCount > 0) {
                    LibraryUnreadBadge.Count(entry.unreadCount)
                } else {
                    LibraryUnreadBadge.Hidden
                }
            }
        }
    }

    private fun downloadBadge(
        entry: LibraryEntry,
        isShown: Boolean,
    ): LibraryDownloadBadge =
        when {
            !isShown -> {
                LibraryDownloadBadge.Hidden
            }

            entry.details.source.isLocal -> {
                LibraryDownloadBadge.Local
            }

            entry.details.activity.downloadedChapters > 0 -> {
                LibraryDownloadBadge.Count(entry.details.activity.downloadedChapters)
            }

            else -> {
                LibraryDownloadBadge.Hidden
            }
        }
}
