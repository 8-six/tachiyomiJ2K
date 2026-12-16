package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind

data class CategoryRecord(
    val name: String,
    val kind: MediaKind,
    val order: Int = 0,
    val flags: Int = 0,
    val mangaSort: Char? = null,
    val parentName: String? = null,
    val trackerStatus: Int = 0,
    val updateInterval: Int = 0,
    val dateAdded: Long = 0,
    val dateModified: Long = 0,
    val updateLastRun: Long = 0,
)
