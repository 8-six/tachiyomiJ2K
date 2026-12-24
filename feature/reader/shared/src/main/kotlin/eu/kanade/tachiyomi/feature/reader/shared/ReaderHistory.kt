package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Where the readers write what was read and for how long. It returns at once and outlives the screen. */
fun interface ReaderHistory {
    fun add(
        key: WorkKey,
        chapterPath: String,
        readAt: Long,
        durationMillis: Long,
    )
}
