package eu.kanade.tachiyomi.core.ui.cover

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Reads a work's custom cover bytes from storage; null when the work has none. */
fun interface CustomCoverSource {
    suspend fun cover(key: WorkKey): ByteArray?
}
