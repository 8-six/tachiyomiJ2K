package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition

internal fun mapLegacyChapters(
    rows: List<LegacyRow>,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        mapLegacyChapter(row = row, accumulator = accumulator)
    }
}

private fun mapLegacyChapter(
    row: LegacyRow,
    accumulator: LegacyImportAccumulator,
) {
    val legacyId = row.requireLong("_id")
    val mangaId = row.requireLong("manga_id")
    val url = row.requireText("url")
    val work = accumulator.worksByLegacyId[mangaId]
    val location = chapterLocation(work = work, legacyId = legacyId, url = url)
    val reason =
        when {
            work == null -> "orphan chapter for missing work $mangaId"
            url.isBlank() -> "empty chapter url"
            url in work.chapterPaths -> "duplicate chapter"
            else -> null
        }

    if (reason != null) {
        accumulator.issue(location = location, reason = reason)

        return
    }

    val position = row.requireLong("last_page_read")

    if (position < 0) {
        accumulator.issue(location = location, reason = "negative chapter position")

        return
    }

    val entryWork = checkNotNull(work)
    val value = readLegacyChapter(row = row, url = url, position = position, kind = entryWork.work.kind)

    entryWork.chapters += value.chapter
    entryWork.chapterDetails += value.record
    entryWork.chapterPaths += url
    accumulator.chaptersByLegacyId[legacyId] = LegacyChapterReference(work = entryWork, chapterPath = url)
}

private fun readLegacyChapter(
    row: LegacyRow,
    url: String,
    position: Long,
    kind: MediaKind,
): LegacyChapterValue {
    val sourceOrder = row.requireLong("source_order")
    val isRead = row.requireBoolean("read")
    val isBookmarked = row.requireBoolean("bookmark")
    val title = row.requireText("name")
    val readingPosition =
        when (kind) {
            MediaKind.MANGA -> ReadingPosition.Page(position)
            MediaKind.NOVEL -> ReadingPosition.Text(position)
        }

    return LegacyChapterValue(
        chapter =
            Chapter(
                path = url,
                title = title,
                sourceOrder = sourceOrder,
                position = readingPosition,
                isRead = isRead,
                isBookmarked = isBookmarked,
            ),
        record =
            ChapterRecord(
                path = url,
                title = title,
                sourceOrder = sourceOrder,
                position = position,
                isRead = isRead,
                isBookmarked = isBookmarked,
                scanlator = row.optionalText("scanlator"),
                bookmarkColor = row.requireInt("bookmark_color"),
                isBlacklisted = row.requireBoolean("blacklisted"),
                dateFetch = row.requireLong("date_fetch"),
                dateUpload = row.requireLong("date_upload"),
                pagesLeft = row.requireLong("pages_left"),
                chapterNumber =
                    row.requireDouble("chapter_number").takeIf { number ->
                        number.isFinite() && number >= 0.0
                    },
                memo = normalizeLegacyMemo(row.optionalText("memo")),
            ),
    )
}

private fun chapterLocation(
    work: LegacyWorkEntry?,
    legacyId: Long,
    url: String,
): String =
    if (work == null) {
        "chapter $legacyId"
    } else {
        "work ${work.work.key.sourceId}:${work.work.key.path} chapter $url"
    }

private data class LegacyChapterValue(
    val chapter: Chapter,
    val record: ChapterRecord,
)
