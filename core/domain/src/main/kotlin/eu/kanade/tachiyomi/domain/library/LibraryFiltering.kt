package eu.kanade.tachiyomi.domain.library

fun LibraryFilter.matches(entry: LibraryEntry): Boolean {
    val details = entry.details
    val isDownloaded = details.source.isLocal || details.activity.downloadedChapters > 0

    return kindMatches(entry) &&
        unreadMatches(entry) &&
        stateMatches(state = downloaded, value = isDownloaded) &&
        stateMatches(state = completed, value = details.publication.status == PublicationStatus.COMPLETED) &&
        trackingMatches(details.activity.tracking) &&
        stateMatches(state = bookmarked, value = entry.bookmarkCount > 0) &&
        seriesTypeMatches(details.publication.seriesType)
}

fun LibraryFilter.filtered(entries: List<LibraryEntry>): List<LibraryEntry> = entries.filter(::matches)

private fun LibraryFilter.kindMatches(entry: LibraryEntry): Boolean = mediaKind == null || entry.kind == mediaKind

private fun LibraryFilter.unreadMatches(entry: LibraryEntry): Boolean =
    when (unread) {
        UnreadFilter.IGNORE -> true
        UnreadFilter.INCLUDE -> entry.unreadCount > 0
        UnreadFilter.EXCLUDE -> entry.unreadCount == 0
        UnreadFilter.UNREAD_AND_UNSTARTED -> entry.unreadCount > 0 && !entry.hasRead
        UnreadFilter.UNREAD_AND_STARTED -> entry.unreadCount > 0 && entry.hasRead
    }

private fun LibraryFilter.trackingMatches(tracking: LibraryTracking): Boolean =
    when (tracked) {
        FilterState.IGNORE -> {
            true
        }

        FilterState.INCLUDE -> {
            if (trackerId == null) {
                tracking.trackedBy.isNotEmpty()
            } else {
                trackerId in tracking.trackedBy
            }
        }

        FilterState.EXCLUDE -> {
            if (trackerId == null) {
                tracking.trackedBy.isEmpty()
            } else {
                trackerId !in tracking.trackedBy
            }
        }
    }

private fun LibraryFilter.seriesTypeMatches(entrySeriesType: SeriesType?): Boolean {
    val filterType = seriesType ?: return true

    return if (filterType == SeriesType.MANHWA) {
        entrySeriesType == SeriesType.MANHWA || entrySeriesType == SeriesType.WEBTOON
    } else {
        entrySeriesType == filterType
    }
}

private fun stateMatches(
    state: FilterState,
    value: Boolean,
): Boolean =
    when (state) {
        FilterState.IGNORE -> true
        FilterState.INCLUDE -> value
        FilterState.EXCLUDE -> !value
    }
