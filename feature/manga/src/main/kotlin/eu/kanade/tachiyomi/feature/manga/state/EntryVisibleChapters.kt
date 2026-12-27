package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

/** The chapters in the order the list shows them, for actions that work on that order. */
internal fun visibleChapters(
    source: EntrySource,
    downloads: Map<String, ChapterDownload>,
): List<Chapter> =
    listed(
        source = source,
        settings = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults),
        scanlators = source.scanlators,
        isDownloaded = { chapter -> downloads[chapter.path]?.status == ChapterDownloadStatus.DOWNLOADED },
    )

private fun listed(
    source: EntrySource,
    settings: ChapterListSettings,
    scanlators: ScanlatorSettings,
    isDownloaded: (Chapter) -> Boolean,
): List<Chapter> =
    ChapterListing.visible(
        // Shown hidden chapters pass the listing as ordinary ones; their rows still mark them.
        chapters =
            if (source.isHiddenShown) {
                source.entry.chapters.map { chapter -> chapter.copy(isBlacklisted = false) }
            } else {
                source.entry.chapters
            },
        settings = settings,
        scanlators = scanlators,
        isSmartMergeGlobal = source.isSmartMergeGlobal,
        isDownloaded = isDownloaded,
    )

/** How many chapters the filters and the hidden scanlators leave out of [visible]. */
internal fun filteredOut(
    source: EntrySource,
    visible: List<Chapter>,
): Int {
    val settings = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults)
    val isFiltered =
        listOf(settings.unread, settings.downloaded, settings.bookmarked).any { it != ChapterTriState.ANY }

    if (!isFiltered && source.scanlators.hidden.isEmpty()) return 0

    val unfiltered =
        settings.copy(
            unread = ChapterTriState.ANY,
            downloaded = ChapterTriState.ANY,
            bookmarked = ChapterTriState.ANY,
        )

    return listed(source, unfiltered, source.scanlators.copy(hidden = emptySet())) { false }.size - visible.size
}
