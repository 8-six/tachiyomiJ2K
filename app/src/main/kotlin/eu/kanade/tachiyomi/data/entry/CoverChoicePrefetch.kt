package eu.kanade.tachiyomi.data.entry

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.feature.manga.state.EntryMetadata
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private const val NEVER = 0
private const val WIFI_ONLY = 1

// A large MangaBaka gallery must not hog the network.
private const val PARALLEL_THUMBNAILS = 4

/**
 * J2K's "Precache cover choices": when a work's details open, asks its trackers for their covers and downloads the
 * thumbnails, as far as the setting allows on this network. [download] fills the image cache with one address.
 */
class CoverChoicePrefetch(
    private val metadata: EntryMetadata,
    private val preferences: Preferences,
    private val network: DownloadNetworkStatus,
    private val download: suspend (url: String) -> Unit,
) {
    suspend fun prefetch(key: WorkKey) {
        val mode = preferences.precacheCoverChoices().get()
        val isAllowed = mode != NEVER && network.isAllowed(onlyOverWifi = mode == WIFI_ONLY)

        if (!isAllowed || metadata.services(key).isEmpty()) return

        val urls =
            metadata
                .lookup(key)
                .covers
                .map { cover -> cover.url }
                .distinct()
        val permits = Semaphore(PARALLEL_THUMBNAILS)

        coroutineScope {
            urls.forEach { url -> launch { permits.withPermit { download(url) } } }
        }
    }
}
