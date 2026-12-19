package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey

/** A work the update touched or tried. [title] is what the library shows for it. */
data class LibraryUpdateWork(
    val key: WorkKey,
    val title: String,
)
