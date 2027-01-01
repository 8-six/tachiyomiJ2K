package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.data.WorkCustomEditing
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field
import eu.kanade.tachiyomi.core.track.sync.toTrack
import okhttp3.OkHttpClient

/**
 * J2K's `TrackMetadataSync`: gets a work's details from its trackers and saves them as the user's edits of the work.
 * Which details, which trackers in which order, and how they combine with what the work has all come from [settings],
 * read again on every sync so a change in the settings applies at once.
 *
 * [client] loads and measures the covers, and [shrinkCover] makes one that is too large to keep small enough.
 */
@Suppress("LongParameterList") // The repositories the sync reads and writes, the trackers, the client and the settings.
class TrackMetadataSync(
    private val trackers: List<TrackService>,
    private val library: LibraryRepository,
    private val tracking: TrackingRepository,
    private val custom: WorkCustomEditing,
    client: OkHttpClient,
    private val settings: () -> TrackMetadataSettings,
    shrinkCover: (ByteArray) -> ByteArray? = { null },
) {
    private val covers = TrackCovers(client = client, shrink = shrinkCover)
    private val anonymous = AnonymousTrackerSearch()
    private val synced = SyncedDetails(custom)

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
    ): MetadataSyncResult = sync(key = key, overwrite = overwrite, current = settings())

    private suspend fun sync(
        key: WorkKey,
        overwrite: Boolean,
        current: TrackMetadataSettings,
    ): MetadataSyncResult {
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
                val applied = apply(key = key, metadata = metadata, overwrite = overwrite, current = current)

                applied.copy(warnings = metadata.warnings + failures + applied.warnings)
            }
        }
    }

    /**
     * Saves [metadata] as the user's edits of the work, see [MetadataEdits]. A cover is only kept for a work in the
     * library, never in place of one the user picked, whatever [overwrite] says: unlike a text, there is no getting it
     * back. A local work is left alone. Returns the details that changed and what went wrong with the cover.
     */
    suspend fun apply(
        key: WorkKey,
        metadata: TrackWorkMetadata,
        overwrite: Boolean,
        current: TrackMetadataSettings = settings(),
    ): MetadataSyncResult.Synced {
        val stored = library.getWork(key)
        val source = library.getWorkMetadata(key)

        if (key.sourceId == LOCAL_SOURCE_ID || stored == null || source == null) {
            return MetadataSyncResult.Synced(changed = emptySet())
        }

        val edits = custom.info(key = key, withCover = false) ?: WorkCustomInfo()
        val untouched = synced.untouched(key)
        val rules = MetadataEdits(settings = current, isOverwriting = overwrite, synced = untouched)
        val (info, changed) =
            rules.edit(metadata = metadata, edits = edits, title = stored.work.title, source = source)
        val isCoverWanted =
            metadata.coverUrl != null && stored.work.isFavorite && (!edits.hasCover || Field.COVER in untouched)
        val (cover, warnings) = if (isCoverWanted) covers.loadBest(metadata) else CoverChange.Keep to emptyList()
        val isNewCover = cover is CoverChange.Replace && !synced.hasCover(key, cover.bytes)
        val all = if (isNewCover) changed + Field.COVER else changed

        if (all.isNotEmpty()) {
            custom.edit(key = key, info = info, cover = if (isNewCover) cover else CoverChange.Keep)
        }

        // What the trackers say and the work already had is theirs too, or a work synced before would never follow.
        val written = if (cover is CoverChange.Replace) all + Field.COVER else all

        synced.remember(key = key, fields = written + rules.agreed(metadata = metadata, edits = info))

        return MetadataSyncResult.Synced(
            changed = all,
            warnings = warnings,
            isCoverMissed = isCoverWanted && cover == CoverChange.Keep,
        )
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
     * The sync when the user refreshes the work itself. With the settings' sync on refresh it is that one; without it,
     * only the details that an earlier sync wrote, and the user left as they were, follow their tracker. [onAsked]
     * runs when there is something to sync. Null when nothing was.
     */
    suspend fun syncOnPull(
        key: WorkKey,
        onAsked: () -> Unit = {},
    ): MetadataSyncResult? {
        val current = settings()
        val followed =
            if (current.isSyncingOnRefresh) current.fields else current.fields intersect synced.untouched(key)

        return if (followed.isEmpty()) {
            null
        } else {
            onAsked()
            sync(
                key = key,
                overwrite = current.isSyncingOnRefresh && current.isOverwritingEdits,
                current = current.copy(fields = followed),
            )
        }
    }

    /**
     * What the work's trackers say of it and every cover they have, without saving anything: what the editor offers to
     * pick from. A tracker that fails is named in [MetadataLookup.failures] and never stops the others.
     */
    suspend fun lookup(key: WorkKey): MetadataLookup {
        val answers = TrackerLookup.ask(sources(key))
        // Every detail is offered, whatever the settings sync by themselves.
        val current =
            settings().copy(fields = Field.entries.toSet(), trackerFields = emptyMap(), isPickingBestCover = false)
        val details = answers.mapNotNull { answer -> answer.details?.let { found -> answer.service to found } }
        val combined =
            MetadataCombiner.combine(
                sources = details.map { found -> MetadataCombiner.Source(tracker = found, fields = current.fields) },
                wanted = current.fields,
                fillGaps = current.isFillingGaps,
                wantAllCovers = false,
                idOf = { (service, _) -> service.id },
                fetch = { (_, found) -> found },
            )

        val offered = answers.flatMap { answer -> answer.covers }.distinctBy { cover -> cover.url }

        return MetadataLookup(
            metadata = combined.metadata,
            covers = offered,
            bestCoverUrl = covers.best(TrackWorkMetadata(covers = offered)).coverUrl,
            names = trackers.associate { it.id to it.name },
            offers = details.map { (service, found) -> service.id to found },
            failures = answers.filter { answer -> answer.isFailed }.map { answer -> answer.service.name },
        )
    }

    /** The cover at [url] as a custom cover, or [CoverChange.Keep] with why when it can't be loaded. */
    suspend fun loadCover(url: String): Pair<CoverChange, String?> = covers.load(url)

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
