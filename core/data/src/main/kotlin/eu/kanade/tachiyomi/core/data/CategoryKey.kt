package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind

data class CategoryKey(
    val kind: MediaKind,
    val name: String,
)
