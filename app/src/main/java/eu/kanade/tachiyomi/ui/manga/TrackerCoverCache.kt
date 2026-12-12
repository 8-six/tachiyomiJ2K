package eu.kanade.tachiyomi.ui.manga

import android.content.Context
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.database.models.Track
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.data.track.TrackManager
import eu.kanade.tachiyomi.data.track.TrackMetadataSync
import eu.kanade.tachiyomi.data.track.TrackService
import eu.kanade.tachiyomi.util.system.isConnectedToWifi
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.withIOContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import timber.log.Timber
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.util.concurrent.TimeUnit

// 8SIX -->

/**
 * What each tracker answered for a manga (details and cover choices), kept while the app runs so the Edit details
 * sheet shows its covers at once. [prefetch] fills it in the background when a manga page opens, and also downloads
 * the cover thumbnails into the image cache, as [PreferencesHelper.precacheCoverChoices] allows.
 */
object TrackerCoverCache {
    private val TTL = TimeUnit.MINUTES.toMillis(30)
    private const val MAX_MANGA = 20

    /** At most this many thumbnails download at once, so a large MangaBaka gallery doesn't hog the network. */
    private const val IMAGE_PARALLELISM = 4

    private class Entry(
        val data: TrackerData.Loaded,
        val savedAt: Long = System.currentTimeMillis(),
    )

    // Access-ordered: the least recently opened manga goes first. Only touched inside synchronized(cache)
    private val cache =
        object : LinkedHashMap<Long, MutableMap<Int, Entry>>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, MutableMap<Int, Entry>>?) = size > MAX_MANGA
        }

    /** The cached answer of tracker [serviceId] for [mangaId], if still fresh. */
    fun get(
        mangaId: Long,
        serviceId: Int,
    ): TrackerData.Loaded? =
        synchronized(cache) {
            cache[mangaId]?.get(serviceId)?.takeIf { System.currentTimeMillis() - it.savedAt < TTL }?.data
        }

    fun put(
        mangaId: Long,
        serviceId: Int,
        data: TrackerData.Loaded,
    ) = synchronized(cache) { cache.getOrPut(mangaId) { HashMap() }[serviceId] = Entry(data) }

    /** Asks [service] for the manga's details and every cover it has. Cached. */
    suspend fun load(
        mangaId: Long,
        track: Track,
        service: TrackService,
    ): TrackerData.Loaded {
        get(mangaId, service.id)?.let { return it }
        val metadata = withIOContext { service.getMangaMetadata(track).withCoverSource(service.id) }
        val extra =
            if (service.id == TrackManager.MANGABAKA && track.media_id > 0) {
                runCatching {
                    withIOContext { Injekt.get<TrackManager>().mangaBaka.getCoverCandidates(track.media_id) }
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
        val covers = (metadata.coverCandidates() + extra).distinctBy { it.url }
        return TrackerData.Loaded(metadata, covers).also { put(mangaId, service.id, it) }
    }

    /**
     * Loads every tracker's covers of [manga] ahead of time and downloads their thumbnails, if the setting allows it
     * on the current network. Failures are ignored: the sheet asks again when opened.
     */
    suspend fun prefetch(
        context: Context,
        manga: Manga,
    ) {
        val mangaId = manga.id ?: return
        val allowed =
            when (Injekt.get<PreferencesHelper>().precacheCoverChoices().get()) {
                0 -> false
                1 -> context.isConnectedToWifi()
                else -> context.isOnline()
            }
        if (!allowed) return
        val sources = runCatching { TrackMetadataSync().getSources(manga) }.getOrNull() ?: return
        if (sources.isEmpty()) return
        val loaded =
            coroutineScope {
                sources
                    .map { (track, service) ->
                        async {
                            runCatching { load(mangaId, track, service) }
                                .onFailure { Timber.d(it, "Could not pre-load covers of ${service.id}") }
                                .getOrNull()
                        }
                    }.awaitAll()
                    .filterNotNull()
            }
        val urls = loaded.flatMap { data -> data.covers.map { it.url } }.distinct()
        val loader = context.imageLoader
        val permits = Semaphore(IMAGE_PARALLELISM)
        coroutineScope {
            urls.forEach { url ->
                async {
                    permits.withPermit {
                        // Into the disk cache only, at the size the sheet shows them: nothing kept in memory
                        val request =
                            ImageRequest
                                .Builder(context)
                                .data(url)
                                .size(THUMBNAIL_WIDTH_PX, THUMBNAIL_WIDTH_PX * 3 / 2)
                                .memoryCachePolicy(CachePolicy.DISABLED)
                                .build()
                        runCatching { loader.execute(request) }
                    }
                }
            }
        }
    }

    private const val THUMBNAIL_WIDTH_PX = 300
}
// 8SIX <--
