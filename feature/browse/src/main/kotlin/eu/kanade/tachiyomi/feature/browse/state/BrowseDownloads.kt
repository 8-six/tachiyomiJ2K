package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** The browse screens' way to the downloaded files of a work. */
fun interface BrowseDownloads {
    /** Deletes the downloads of [key] unless it is back in the library; outlives the screen that asked. */
    fun deleteRemoved(key: WorkKey)
}
