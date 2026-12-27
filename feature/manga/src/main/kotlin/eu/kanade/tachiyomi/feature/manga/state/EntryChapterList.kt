package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge
import eu.kanade.tachiyomi.domain.library.ScanlatorCoverage
import java.text.DateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

/** The list part of the details screen, built from what is stored and the download states. */
data class EntryChapterList(
    val rows: List<EntryChapterRow>,
    val readingTarget: EntryReadingTarget?,
    val settings: EntryListSettings,
    val scanlators: EntryScanlators,
)

internal fun buildChapterList(
    source: EntrySource,
    downloads: Map<String, ChapterDownload>,
): EntryChapterList {
    val shown = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults)
    val visible = visibleChapters(source = source, downloads = downloads)
    // J2K's details screen shows numbers with up to three decimals; one formatter serves the whole list.
    val numbers = DecimalFormat("#.###", DecimalFormatSymbols(Locale.ROOT))
    val dates = uploadDateFormat(source.dateFormat)
    val naming = naming(source.nameFormat, visible, numbers)

    val hidden =
        source.entry.chapters
            .filter { chapter -> chapter.isBlacklisted }
            .mapTo(HashSet()) { it.path }

    val rows =
        visible.map { chapter ->
            chapter
                .toRow(download = downloads[chapter.path], numbers = numbers, dates = dates, naming = naming)
                .copy(isHidden = chapter.path in hidden, readAt = source.readTimes[chapter.path] ?: 0L)
        }

    return EntryChapterList(
        rows = if (source.isMissingShown) rows.withMissing(visible) else rows,
        readingTarget = readingTarget(source = source, visible = visible, sort = shown.sort, numbers = numbers),
        settings =
            EntryListSettings(
                shown = shown,
                isLocalSort = ChapterFlags.isLocalSort(source.chapterFlags),
                isLocalFilter = ChapterFlags.isLocalFilter(source.chapterFlags),
                isHiddenShown = source.isHiddenShown,
            ),
        scanlators = scanlators(source),
    )
}

// J2K's button continues at the first unread chapter; once all are read, `auto_reread` lets it start over.
private fun readingTarget(
    source: EntrySource,
    visible: List<Chapter>,
    sort: ChapterSortOrder,
    numbers: DecimalFormat,
): EntryReadingTarget? {
    val next = ChapterListing.nextUnread(visible = visible, sort = sort)
    val chapter = next ?: first(source, visible, sort)

    return chapter?.let {
        EntryReadingTarget(
            chapterPath = chapter.path,
            number = formatNumber(chapter.chapterNumber, numbers),
            isResume = next != null && chapter.position.index > 0,
            isFirst = source.entry.chapters.none { stored -> stored.isRead || stored.position.index > 0 },
            reread =
                when {
                    next != null -> EntryReread.NONE
                    source.autoReread == 1 -> EntryReread.ASK
                    else -> EntryReread.RESET
                },
        )
    }
}

// The first chapter in reading order, as if none were read.
private fun first(
    source: EntrySource,
    visible: List<Chapter>,
    sort: ChapterSortOrder,
): Chapter? =
    // A filter can leave only read chapters in view while others stay unread; that work is not finished.
    if (source.autoReread == 0 || !source.entry.chapters.all { chapter -> chapter.isRead }) {
        null
    } else {
        ChapterListing.nextUnread(visible = visible.map { chapter -> chapter.copy(isRead = false) }, sort = sort)
    }

/** The chapters in the order the list shows them, for actions that work on that order. */
internal fun visibleChapters(
    source: EntrySource,
    downloads: Map<String, ChapterDownload>,
): List<Chapter> =
    ChapterListing.visible(
        // Shown hidden chapters pass the listing as ordinary ones; their rows still mark them.
        chapters =
            if (source.isHiddenShown) {
                source.entry.chapters.map { chapter -> chapter.copy(isBlacklisted = false) }
            } else {
                source.entry.chapters
            },
        settings = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults),
        scanlators = source.scanlators,
        isSmartMergeGlobal = source.isSmartMergeGlobal,
        isDownloaded = { chapter -> downloads[chapter.path]?.status == ChapterDownloadStatus.DOWNLOADED },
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

private fun Chapter.toRow(
    download: ChapterDownload?,
    numbers: DecimalFormat,
    dates: DateFormat?,
    naming: ChapterNaming,
): EntryChapterRow =
    EntryChapterRow(
        path = path,
        title = title,
        isRead = isRead,
        position = position.index,
        isBookmarked = isBookmarked,
        bookmarkColor = bookmarkColor,
        scanlator = scanlator,
        number = formatNumber(chapterNumber, numbers),
        download = download,
        naming = naming,
        uploadDate = dateUpload.takeIf { millis -> millis > 0 }?.let { millis -> dates?.format(Date(millis)) },
        // Without a date format J2K shows how long ago the chapter came out; the row formats it on screen.
        uploadedAt = dateUpload.takeIf { millis -> millis > 0 && dates == null } ?: 0L,
    )

// Format 2 falls back to the bare number for the whole list when any chapter has no title or no number.
private fun naming(
    format: Int,
    chapters: List<Chapter>,
    numbers: DecimalFormat,
): ChapterNaming {
    val isComplete =
        chapters.all { chapter -> chapter.title.isNotBlank() && formatNumber(chapter.chapterNumber, numbers) != null }

    return when {
        format == 1 -> ChapterNaming.NUMBER_AND_TITLE
        format != 2 -> ChapterNaming.SOURCE
        isComplete -> ChapterNaming.NUMBER_AND_TITLE
        else -> ChapterNaming.NUMBER_ONLY
    }
}

// Sources mark a missing number with -1.
private fun formatNumber(
    number: Double?,
    format: DecimalFormat,
): String? = number?.takeIf { value -> value >= 0.0 }?.let(format::format)

// An empty pattern gives J2K's relative time ("2 days ago"); a bad pattern falls back to the same.
private fun uploadDateFormat(pattern: String): DateFormat? =
    if (pattern.isEmpty()) {
        null
    } else {
        runCatching { SimpleDateFormat(pattern, Locale.getDefault()) }.getOrNull()
    }

// J2K counts the whole chapter numbers skipped between two neighbors; side chapters (-1) and repeats leave no gap.
private fun List<EntryChapterRow>.withMissing(chapters: List<Chapter>): List<EntryChapterRow> {
    val rows =
        mapIndexed { index, row ->
            val above =
                chapters
                    .getOrNull(index - 1)
                    ?.chapterNumber
                    ?.takeIf { number -> number >= 0.0 }
                    ?.let(::floor)
            val own = chapters[index].chapterNumber?.takeIf { number -> number >= 0.0 }?.let(::floor)
            val range = gapRange(above, own)

            row.copy(missingBefore = range?.count ?: 0, missingBeforeRange = range)
        }

    val first = chapters.firstOrNull()?.chapterNumber?.takeIf { number -> number >= 0.0 }
    val last = chapters.lastOrNull()?.chapterNumber?.takeIf { number -> number >= 0.0 }

    if (rows.isEmpty() || first == null || last == null) return rows

    // J2K also marks the chapters missing before the oldest one, when the source starts after chapter 1.
    val isDescending = first > last
    val leading = (floor(if (isDescending) last else first).toInt() - 1).coerceAtLeast(0)
    val range = if (leading > 0) ChapterRange(start = 1, end = leading) else null

    return when {
        leading == 0 -> rows
        isDescending -> rows.dropLast(1) + rows.last().copy(missingAfter = leading, missingAfterRange = range)
        else -> listOf(rows.first().copy(missingBefore = leading, missingBeforeRange = range)) + rows.drop(1)
    }
}

private fun gapRange(
    above: Double?,
    own: Double?,
): ChapterRange? {
    if (above == null || own == null) return null

    val start = minOf(a = above, b = own).toInt() + 1
    val end = maxOf(a = above, b = own).toInt() - 1

    return if (start <= end) ChapterRange(start = start, end = end) else null
}
