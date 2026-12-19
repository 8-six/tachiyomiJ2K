package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge
import eu.kanade.tachiyomi.domain.library.ScanlatorCoverage
import java.text.DateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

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
    // J2K's details screen shows numbers with up to three decimals; one formatter serves the whole list.
    val numbers = DecimalFormat("#.###", DecimalFormatSymbols(Locale.ROOT))
    val dates = uploadDateFormat(source.dateFormat)
    val naming = naming(source.nameFormat, visible, numbers)

    val rows =
        visible.map { chapter ->
            chapter.toRow(download = downloads[chapter.path], numbers = numbers, dates = dates, naming = naming)
        }

    return EntryChapterList(
        rows = if (source.isMissingShown) rows.withMissing(visible) else rows,
        readingTarget = readingTarget(source = source, visible = visible, sort = shown.sort, numbers = numbers),
        settings =
            EntryListSettings(
                shown = shown,
                isLocalSort = ChapterFlags.isLocalSort(source.chapterFlags),
                isLocalFilter = ChapterFlags.isLocalFilter(source.chapterFlags),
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

private fun Chapter.toRow(
    download: EntryChapterDownload?,
    numbers: DecimalFormat,
    dates: DateFormat,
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
        uploadDate = dateUpload.takeIf { millis -> millis > 0 }?.let { millis -> dates.format(Date(millis)) },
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

// An empty pattern follows the system's short date, as J2K does; a bad pattern falls back to the same.
private fun uploadDateFormat(pattern: String): DateFormat =
    if (pattern.isEmpty()) {
        DateFormat.getDateInstance(DateFormat.SHORT)
    } else {
        runCatching { SimpleDateFormat(pattern, Locale.getDefault()) }
            .getOrElse { DateFormat.getDateInstance(DateFormat.SHORT) }
    }

// J2K counts the whole chapter numbers skipped between two neighbors; side chapters (-1) and repeats leave no gap.
private fun List<EntryChapterRow>.withMissing(chapters: List<Chapter>): List<EntryChapterRow> =
    mapIndexed { index, row ->
        val above = chapters.getOrNull(index - 1)?.chapterNumber?.takeIf { number -> number >= 0.0 }
        val own = chapters[index].chapterNumber?.takeIf { number -> number >= 0.0 }
        val gap = if (above != null && own != null) abs(floor(above) - floor(own)).toInt() - 1 else 0

        row.copy(missingBefore = gap.coerceAtLeast(0))
    }
