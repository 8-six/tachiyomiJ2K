package eu.kanade.tachiyomi.domain.catalog

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

data class CatalogItem(
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val thumbnailUrl: String? = null,
)
