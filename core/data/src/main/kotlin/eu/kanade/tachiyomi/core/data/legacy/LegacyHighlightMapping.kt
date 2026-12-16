package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.HighlightRecord

internal fun mapLegacyHighlights(
    rows: List<LegacyRow>,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        val legacyId = row.requireLong("_id")
        val mangaId = row.requireLong("manga_id")
        val chapterId = row.requireLong("chapter_id")
        val work = accumulator.worksByLegacyId[mangaId]
        val reference = accumulator.chaptersByLegacyId[chapterId]
        val location =
            if (work == null) {
                "highlight $legacyId"
            } else {
                "work ${work.work.key.sourceId}:${work.work.key.path} highlight $legacyId"
            }

        val start = row.requireLong("start_offset")
        val end = row.requireLong("end_offset")
        val text = row.requireText("text")
        val color = row.requireInt("color")
        val note = row.optionalText("note")
        val dateCreated = row.requireLong("date_created")
        val key = legacyHighlightKey(reference = reference, start = start, end = end)

        val reason =
            when {
                work == null -> "orphan highlight for missing work $mangaId"
                reference == null -> "orphan highlight for missing chapter $chapterId"
                reference.work.work.key != work.work.key -> "highlight chapter belongs to another work"
                key == null -> "invalid highlight offsets"
                text.isBlank() -> "empty highlight text"
                key in work.highlightKeys -> "duplicate highlight"
                else -> null
            }

        if (reason != null) {
            accumulator.issue(location = location, reason = reason)
        } else {
            val entry = checkNotNull(work)
            val chapter = checkNotNull(reference)
            val highlightKey = checkNotNull(key)

            entry.highlights +=
                HighlightRecord(
                    workKey = entry.work.key,
                    chapterPath = chapter.chapterPath,
                    start = highlightKey.second,
                    end = highlightKey.third,
                    text = text,
                    color = color,
                    note = note,
                    dateCreated = dateCreated,
                )
            entry.highlightKeys += highlightKey
        }
    }
}

private fun legacyHighlightKey(
    reference: LegacyChapterReference?,
    start: Long,
    end: Long,
): Triple<String, Int, Int>? =
    if (start in 0..Int.MAX_VALUE.toLong() && end in 0..Int.MAX_VALUE.toLong() && end >= start) {
        Triple(
            first = reference?.chapterPath.orEmpty(),
            second = start.toInt(),
            third = end.toInt(),
        )
    } else {
        null
    }
