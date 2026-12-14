package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind

internal data class WorkSeed(
    val sourceId: Long = 1L,
    val path: String = "/work",
    val title: String = "Work",
    val kind: MediaKind = MediaKind.MANGA,
    val isFavorite: Boolean = true,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val status: Long = 0L,
    val dateAdded: Long = 0L,
)
