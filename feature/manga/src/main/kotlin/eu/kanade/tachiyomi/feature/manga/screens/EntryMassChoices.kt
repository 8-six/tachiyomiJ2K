package eu.kanade.tachiyomi.feature.manga.screens

import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

/** What J2K's toolbar offers for many chapters at once, from what the list holds now. */
internal data class EntryMassChoices(
    val hasDownloads: Boolean,
    val hasBookmarks: Boolean,
    val hasUnread: Boolean,
    val hasRead: Boolean,
)

internal val EntryUiState.massChoices: EntryMassChoices
    get() =
        EntryMassChoices(
            hasDownloads = !header.isLocal && downloads.values.any { it.status == ChapterDownloadStatus.DOWNLOADED },
            hasBookmarks = chapters.any { row -> row.isBookmarked },
            hasUnread = chapters.any { row -> !row.isRead },
            hasRead = chapters.any { row -> row.isRead },
        )
