package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.data.WorkCustomEditing
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field
import eu.kanade.tachiyomi.core.track.sync.toTrack
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import java.io.IOException

/**
 * J2K's `TrackMetadataSync`: gets a work's details from its trackers and saves them as the user's edits of the work.
 * Which details, which trackers in which order, and how they combine with what the work has all come from [settings],
 * read again on every sync so a change in the settings applies at once.
 *
 * [client] loads and measures the covers.
 */
@Suppress("LongParameterList") // The repositories the sync reads and writes, the trackers, the client and the settings.
class TrackMetadataSync(
    private val trackers: List<TrackService>,
    private val library: LibraryRepository,
    private val tracking: TrackingRepository,
    private val custom: WorkCustomEditing,
    client: OkHttpClient,
    private val settings: () -> TrackMetadataSettings,
) {
    private val covers = TrackCovers(client)
    private val anonymous = AnonymousTrackerSearch()

    /**
     * The tracks of the work whose tracker can provide details, in the order they are asked in: the work's own
     * preferred tracker first, then the order of the settings. With [isOnlyEnabled], the trackers the user turned off
     * are left out. When the settings allow it, trackers without an account are searched by the work's title.
     */
    suspend fun sources(
        key: WorkKey,
        isOnlyEnabled: Boolean = true,
    ): List<Pair<Track, TrackService>> {
        val current = settings()
        val isWanted = { service: TrackService ->
            service.supportsMetadata && (!isOnlyEnabled || current.isTrackerEnabled(service.id))
        }

        val tracked =
            tracking.getTracking(key).mapNotNull { record ->
                val service = trackers.firstOrNull { it.id == record.syncId }

                if (service != null && isWanted(service)) record.toTrack() to service else null
            }

        val untracked =
            trackers.filter { service ->
                service.supportsAnonymousMetadata && tracked.none { it.second.id == service.id } && isWanted(service)
            }

        val found =
            if (current.isUsingAnonymousTrackers && key.sourceId != LOCAL_SOURCE_ID && untracked.isNotEmpty()) {
                search(key = key, services = untracked)
            } else {
                emptyList()
            }

        val preferred = library.getWorkMetadata(key)?.run { preferredTracker.takeIf { it != 0 } }
        val order = current.trackerOrder

        return (tracked + found).sortedBy { (_, service) ->
            when (service.id) {
                preferred -> -1
                in order -> order.indexOf(service.id)
                else -> order.size
            }
        }
    }

    /**
     * Gets the details of the work's trackers and saves them, see [apply]: the first tracker that has a detail
     * provides it, see [MetadataCombiner], and the cover is picked as the settings say. A tracker that fails doesn't
     * stop the others; what it said is in the warnings.
     */
    suspend fun sync(
        key: WorkKey,
        overwrite: Boolean,
    ): MetadataSyncResult {
        val current = settings()
        val sources = sources(key)
        val (metadata, failures) = if (sources.isEmpty()) null to emptyList() else fetch(sources, current)

        return when {
            sources.isEmpty() -> {
                MetadataSyncResult.NoSources
            }

            metadata == null && failures.isNotEmpty() -> {
                MetadataSyncResult.Failed(failures)
            }

            // No tracker had anything to say about the details that are synced.
            metadata == null -> {
                MetadataSyncResult.Synced(changed = emptySet())
            }

            else -> {
                val applied = apply(key = key, metadata = metadata, overwrite = overwrite)

                applied.copy(warnings = metadata.warnings + failures + applied.warnings)
            }
        }
    }

    /**
     * Saves [metadata] as the user's edits of the work, see [MetadataEdits]. A cover is only kept for a work in the
     * library, and a local work is left alone. Returns the details that changed and what went wrong with the cover.
     */
    suspend fun apply(
        key: WorkKey,
        metadata: TrackWorkMetadata,
        overwrite: Boolean,
    ): MetadataSyncResult.Synced {
        val stored = library.getWork(key)
        val source = library.getWorkMetadata(key)

        if (key.sourceId == LOCAL_SOURCE_ID || stored == null || source == null) {
            return MetadataSyncResult.Synced(changed = emptySet())
        }

        val edits = custom.info(key = key, withCover = false) ?: WorkCustomInfo()
        val (info, changed) =
            MetadataEdits(settings = settings(), isOverwriting = overwrite)
                .edit(metadata = metadata, edits = edits, title = stored.work.title, source = source)
        val coverUrl = metadata.coverUrl?.takeIf { stored.work.isFavorite && (overwrite || !edits.hasCover) }
        val (cover, warning) = coverUrl?.let { covers.load(it) } ?: CoverChange.Keep to null
        val all = if (cover == CoverChange.Keep) changed else changed + Field.COVER

        if (all.isNotEmpty()) custom.edit(key = key, info = info, cover = cover)

        return MetadataSyncResult.Synced(changed = all, warnings = listOfNotNull(warning))
    }

    /**
     * J2K's sync after a tracker that provides details was linked to the work, when the settings ask for it. Details
     * the user edited are kept unless the settings say to replace them. Null when nothing was synced.
     */
    suspend fun syncAfterLink(
        key: WorkKey,
        syncId: Int,
    ): MetadataSyncResult? {
        val current = settings()
        val isProviding = trackers.firstOrNull { it.id == syncId }?.supportsMetadata == true

        return if (current.isSyncingOnLink && isProviding) sync(key, overwrite = current.isOverwritingEdits) else null
    }

    /** J2K's sync whenever tracking is refreshed, when the settings ask for it. Null when nothing was synced. */
    suspend fun syncOnRefresh(key: WorkKey): MetadataSyncResult? {
        val current = settings()

        return if (current.isSyncingOnRefresh) sync(key, overwrite = current.isOverwritingEdits) else null
    }

    /**
     * What the work's trackers say of it and every cover they have, without saving anything: what the editor offers to
     * pick from. A tracker that fails is named in [MetadataLookup.failures].
     */
    suspend fun lookup(key: WorkKey): MetadataLookup =
        coroutineScope {
            val current =
                settings().copy(fields = Field.entries.toSet(), trackerFields = emptyMap(), isPickingBestCover = false)
            val sources = sources(key)
            val details = async { if (sources.isEmpty()) null to emptyList() else fetch(sources, current) }
            val pending =
                sources.map { (track, service) ->
                    async {
                        try {
                            service.covers(track).map { it.copy(source = service.id) } to null
                        } catch (e: IOException) {
                            emptyList<CoverCandidate>() to "${service.name}: ${e.message ?: e.javaClass.simpleName}"
                        }
                    }
                }

            val covers = pending.awaitAll()
            val (metadata, failures) = details.await()

            MetadataLookup(
                metadata = metadata,
                covers = covers.flatMap { it.first }.distinctBy { it.url },
                names = trackers.associate { it.id to it.name },
                failures = (failures + covers.mapNotNull { it.second }).distinct(),
            )
        }

    /** The cover at [url] as a custom cover, or [CoverChange.Keep] when it can't be loaded. */
    suspend fun loadCover(url: String): CoverChange = covers.load(url).first

    private suspend fun fetch(
        sources: List<Pair<Track, TrackService>>,
        current: TrackMetadataSettings,
    ): Pair<TrackWorkMetadata?, List<String>> {
        val isPickingCover = current.isPickingBestCover && Field.COVER in current.fields
        val result =
            MetadataCombiner.combine(
                sources = sources.map { source -> MetadataCombiner.Source(source, current.fieldsOf(source.second.id)) },
                wanted = current.fields,
                fillGaps = current.isFillingGaps,
                wantAllCovers = isPickingCover,
                idOf = { (_, service) -> service.id },
                fetch = { (track, service) ->
                    service.metadata(track).filter(current.fieldsOf(service.id)).withCoverSource(service.id)
                },
            )
        val names = trackers.associate { it.id to it.name }
        val failures = result.failures.map { (id, message) -> "${names[id] ?: id.toString()}: $message" }
        val merged = result.metadata

        return (if (merged != null && isPickingCover) covers.best(merged) else merged) to failures
    }

    private suspend fun search(
        key: WorkKey,
        services: List<TrackService>,
    ): List<Pair<Track, TrackService>> {
        val title = library.getWork(key)?.run { work.title }.orEmpty()
        val edited = custom.info(key = key, withCover = false)?.title

        return anonymous.find(key = key, services = services, query = title, titles = setOfNotNull(title, edited))
    }

    private companion object {
        const val LOCAL_SOURCE_ID = 0L
    }
}
