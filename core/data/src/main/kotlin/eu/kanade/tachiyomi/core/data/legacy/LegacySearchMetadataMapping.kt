package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.SearchMetadataRecord

internal fun mapLegacySearchMetadata(
    rows: List<LegacyRow>,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        val mangaId = row.requireLong("manga_id")
        val work = accumulator.worksByLegacyId[mangaId]
        val location = "search_metadata $mangaId"
        val uploader = row.optionalText("uploader")
        val extra = row.requireText("extra")
        val indexedExtra = row.optionalText("indexed_extra")
        val extraVersion = row.requireInt("extra_version")
        val reason =
            when {
                work == null -> "orphan search metadata for missing work $mangaId"
                work.work.key in accumulator.searchMetadataKeys -> "duplicate search metadata"
                else -> null
            }

        if (reason != null) {
            accumulator.issue(location = location, reason = reason)
        } else {
            val entry = checkNotNull(work)

            accumulator.searchMetadata +=
                SearchMetadataRecord(
                    workKey = entry.work.key,
                    uploader = uploader,
                    extra = extra,
                    indexedExtra = indexedExtra,
                    extraVersion = extraVersion,
                )
            accumulator.searchMetadataKeys += entry.work.key
        }
    }
}
