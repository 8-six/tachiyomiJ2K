package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.SearchMetadataAll
import eu.kanade.tachiyomi.core.database.SearchMetadataByIndexedExtra
import eu.kanade.tachiyomi.core.database.SearchMetadataByUploader
import eu.kanade.tachiyomi.core.database.SearchMetadataByWork
import eu.kanade.tachiyomi.core.domain.WorkKey

internal fun mapSearchMetadata(
    row: SearchMetadataByWork,
    workKey: WorkKey,
): SearchMetadataRecord =
    mapSearchMetadata(
        workKey = workKey,
        uploader = row.uploader,
        extra = row.extra,
        indexedExtra = row.indexed_extra,
        extraVersion = row.extra_version,
    )

internal fun mapSearchMetadata(row: SearchMetadataAll): SearchMetadataRecord =
    mapSearchMetadata(
        workKey = WorkKey(sourceId = row.source_id, path = row.work_path),
        uploader = row.uploader,
        extra = row.extra,
        indexedExtra = row.indexed_extra,
        extraVersion = row.extra_version,
    )

internal fun mapSearchMetadata(row: SearchMetadataByIndexedExtra): SearchMetadataRecord =
    mapSearchMetadata(
        workKey = WorkKey(sourceId = row.source_id, path = row.work_path),
        uploader = row.uploader,
        extra = row.extra,
        indexedExtra = row.indexed_extra,
        extraVersion = row.extra_version,
    )

internal fun mapSearchMetadata(row: SearchMetadataByUploader): SearchMetadataRecord =
    mapSearchMetadata(
        workKey = WorkKey(sourceId = row.source_id, path = row.work_path),
        uploader = row.uploader,
        extra = row.extra,
        indexedExtra = row.indexed_extra,
        extraVersion = row.extra_version,
    )

private fun mapSearchMetadata(
    workKey: WorkKey,
    uploader: String?,
    extra: String,
    indexedExtra: String?,
    extraVersion: Long,
): SearchMetadataRecord =
    SearchMetadataRecord(
        workKey = workKey,
        uploader = uploader,
        extra = extra,
        indexedExtra = indexedExtra,
        extraVersion = extraVersion.toInt(),
    )
