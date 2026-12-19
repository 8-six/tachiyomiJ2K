package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge
import eu.kanade.tachiyomi.domain.library.ScanlatorCoverage
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** The list part of the details screen, built from what is stored and the download states. */
internal data class EntryChapterList(
    val rows: List<EntryChapterRow>,
    val readingTarget: EntryReadingTarget?,
    val settings: EntryListSettings,
    val scanlators: EntryScanlators,
)

internal fun buildChapterList(
    source: EntrySource,
    downloads: Map<String, EntryChapterDownload>,
): EntryChapterList {
    val shown = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults)
    val visible = visibleChapters(source = source, downloads = downloads)
    val next = ChapterListing.nextUnread(visible = visible, sort = shown.sort)

    return EntryChapterList(
        rows = visible.map { chapter -> chapter.toRow(download = downloads[chapter.path]) },
        readingTarget =
            next?.let { chapter ->
                EntryReadingTarget(
                    chapterPath = chapter.path,
                    number = formatNumber(chapter.chapterNumber),
                    isResume = chapter.position.index > 0,
                    isFirst = source.entry.chapters.none { stored -> stored.isRead || stored.position.index > 0 },
                )
            },
        settings =
            EntryListSettings(
                shown = shown,
                isLocalSort = ChapterFlags.isLocalSort(source.chapterFlags),
                isLocalFilter = ChapterFlags.isLocalFilter(source.chapterFlags),
            ),
        scanlators = scanlators(source),
    )
}

/** The chapters in the order the list shows them, for actions that work on that order. */
internal fun visibleChapters(
    source: EntrySource,
    downloads: Map<String, EntryChapterDownload>,
): List<Chapter> =
    ChapterListing.visible(
        chapters = source.entry.chapters,
        settings = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults),
        scanlators = source.scanlators,
        isSmartMergeGlobal = source.isSmartMergeGlobal,
        isDownloaded = { chapter -> downloads[chapter.path]?.status == EntryDownloadStatus.DOWNLOADED },
    )

private fun scanlators(source: EntrySource): EntryScanlators {
    val chapters = source.entry.chapters
    val names = chapters.flatMap { chapter -> LibrarySmartMerge.scanlators(chapter.scanlator) }.toSet()
    val counts = ScanlatorCoverage.stats(chapters).mapValues { (_, stats) -> stats.count }

    return EntryScanlators(
        order =
            ScanlatorCoverage.order(
                scanlators = names,
                priority = source.scanlators.priority,
                counts = counts,
            ),
        hidden = source.scanlators.hidden.intersect(names),
        mergeMode = source.scanlators.mergeMode,
    )
}

private fun Chapter.toRow(download: EntryChapterDownload?): EntryChapterRow =
    EntryChapterRow(
        path = path,
        title = title,
        isRead = isRead,
        position = position.index,
        isBookmarked = isBookmarked,
        bookmarkColor = bookmarkColor,
        scanlator = scanlator,
        number = formatNumber(chapterNumber),
        download = download,
        dateUpload = dateUpload,
    )

// J2K's details screen shows numbers with up to three decimals; sources mark a missing number with -1.
private fun formatNumber(number: Double?): String? =
    number?.takeIf { value -> value >= 0.0 }?.let { value ->
        DecimalFormat("#.###", DecimalFormatSymbols(Locale.ROOT)).format(value)
    }
