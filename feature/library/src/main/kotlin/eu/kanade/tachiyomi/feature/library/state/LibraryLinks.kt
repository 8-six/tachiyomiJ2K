package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** The works' web addresses, for J2K's selection "Share"; the app asks each work's online source. */
fun interface LibraryLinks {
    /** The work's address on its source, or null for a local work or a source that cannot give one. */
    suspend fun workUrl(key: WorkKey): String?
}
