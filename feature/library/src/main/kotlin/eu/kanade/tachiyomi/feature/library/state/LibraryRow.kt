package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

data class LibraryRow(
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val readCount: Int,
    val totalCount: Int,
)
