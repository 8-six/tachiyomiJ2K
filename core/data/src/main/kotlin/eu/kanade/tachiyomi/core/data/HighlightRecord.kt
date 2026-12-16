package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey

data class HighlightRecord(
    val id: Long? = null,
    val workKey: WorkKey,
    val chapterPath: String,
    val start: Int,
    val end: Int,
    val text: String,
    val color: Int = 0,
    val note: String? = null,
    val dateCreated: Long = 0,
)
