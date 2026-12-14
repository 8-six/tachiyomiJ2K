package eu.kanade.tachiyomi.core.domain

data class Work(
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val isFavorite: Boolean,
)
