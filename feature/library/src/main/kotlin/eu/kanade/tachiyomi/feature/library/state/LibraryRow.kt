package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind

data class LibraryRow(
    val id: String,
    val title: String,
    val kind: MediaKind,
    val readCount: Int,
    val totalCount: Int,
)
