package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey

data class SearchMetadataRecord(
    val workKey: WorkKey,
    val uploader: String?,
    val extra: String,
    val indexedExtra: String?,
    val extraVersion: Int = 0,
)
