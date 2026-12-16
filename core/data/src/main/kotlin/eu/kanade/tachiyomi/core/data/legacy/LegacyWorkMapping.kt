package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

internal fun mapLegacyWorks(
    rows: List<LegacyRow>,
    version: Int,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        val legacyId = row.requireLong("_id")
        val sourceId = row.requireLong("source")
        val url = row.requireText("url")
        val contentOrdinal = if (version >= 30) row.requireInt("content_type") else 0
        val kind = mediaKindFor(contentOrdinal)
        val key = WorkKey(sourceId = sourceId, path = url)
        val location = "work $sourceId:$url"
        val reason =
            when {
                accumulator.worksByLegacyId.containsKey(legacyId) -> "duplicate legacy manga id"
                url.isBlank() -> "empty work url"
                kind == null -> "unknown content type $contentOrdinal"
                accumulator.hasWorkKey(key) -> "duplicate work"
                else -> null
            }

        if (reason != null) {
            accumulator.issue(
                location = if (reason == "duplicate legacy manga id") "mangas $legacyId" else location,
                reason = reason,
            )
            continue
        }

        val work =
            Work(
                key = key,
                title = row.requireText("title"),
                kind = checkNotNull(kind),
                isFavorite = row.requireBoolean("favorite"),
            )
        val metadata =
            WorkMetadata(
                author = row.optionalText("author"),
                artist = row.optionalText("artist"),
                description = row.optionalText("description"),
                genres = parseLegacyGenres(row.optionalText("genre")),
                status = row.requireInt("status"),
                thumbnailUrl = row.optionalText("thumbnail_url"),
                dateAdded = row.optionalLong("date_added") ?: 0L,
                chapterFlags = row.requireInt("chapter_flags"),
                viewerFlags = row.requireInt("viewer"),
                lastUpdate = row.optionalLong("last_update") ?: 0L,
                isInitialized = row.requireBoolean("initialized"),
                isTitleHidden = row.requireBoolean("hideTitle"),
                filteredScanlators = row.optionalText("filtered_scanlators"),
                scanlatorPriority = row.optionalText("scanlator_priority"),
                smartMergeMode = row.requireInt("smart_merge_mode"),
                preferredTracker = row.requireInt("preferred_tracker"),
                updateStrategy = row.requireInt("update_strategy"),
                memo = normalizeLegacyMemo(row.optionalText("memo")),
                isContentTypeLocked = if (version >= 30) row.requireBoolean("content_type_locked") else false,
            )

        accumulator.addWork(LegacyWorkEntry(legacyId = legacyId, work = work, metadata = metadata))
    }
}
