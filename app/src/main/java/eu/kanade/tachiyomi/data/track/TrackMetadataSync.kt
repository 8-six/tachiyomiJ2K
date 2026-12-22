package eu.kanade.tachiyomi.data.track

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.cache.CoverCache
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.database.models.Track
import eu.kanade.tachiyomi.data.database.models.isNovel
import eu.kanade.tachiyomi.data.library.CustomMangaManager
import eu.kanade.tachiyomi.data.track.metadata.CoverChooser
import eu.kanade.tachiyomi.data.track.metadata.ImageDimensions
import eu.kanade.tachiyomi.data.track.metadata.MetadataApply
import eu.kanade.tachiyomi.data.track.metadata.MetadataCombiner
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata.Field
import eu.kanade.tachiyomi.data.track.model.TrackSearch
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.util.isLocal
import eu.kanade.tachiyomi.util.system.executeOnIO
import eu.kanade.tachiyomi.util.system.withIOContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.Headers
import timber.log.Timber
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import uy.kohesive.injekt.injectLazy
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Gets series information from the trackers a manga is tracked with and applies it to the manga. Which details are
 * used, which tracker is asked first and how they are combined with what the manga has is set in the tracking settings,
 * see [TrackPreferences].
 */
class TrackMetadataSync {
    private val db: DatabaseHelper by injectLazy()
    private val trackManager: TrackManager by injectLazy()
    private val trackPreferences: TrackPreferences by injectLazy()
    private val network: NetworkHelper by injectLazy()
    private val coverCache: CoverCache by injectLazy()
    private val customMangaManager: CustomMangaManager by injectLazy()

    private companion object {
        const val MEASURE_BYTES = 65536

        val UNKNOWN_SIZE = 0 to 0

        // Sizes don't change, and a sync of every tracker would otherwise measure the same covers again
        val imageSizes = ConcurrentHashMap<String, Pair<Int, Int>>()

        // 8SIX -->
        // Looked up once per manga and tracker while the app runs
        val anonymousMatches = ConcurrentHashMap<String, Match>()
        // 8SIX <--
    }

    /**
     * The tracks of [manga] whose tracker is able to provide details, in the order they are asked in: the preferred
     * tracker first, then the others in the order set in the settings ([TrackManager.metadataOrder]).
     *
     * @param onlyEnabled leave out the trackers the user turned off for syncing details, see
     *   [TrackPreferences.isMetadataTrackerEnabled].
     */
    suspend fun getSources(
        manga: Manga,
        onlyEnabled: Boolean = false,
    ): List<Pair<Track, TrackService>> {
        // KMK -->
        val preferred = manga.preferred_tracker.takeIf { it != 0 }
        // KMK <--
        // 8SIX: the order set in the settings (preferred tracker first until it is changed)
        val priority = trackManager.metadataOrder()
        val tracked =
            db
                .getTracks(manga)
                .executeOnIO()
                .mapNotNull { track ->
                    val service = trackManager.getService(track.sync_id) ?: return@mapNotNull null
                    if (service.supportsMetadata &&
                        (!onlyEnabled || trackPreferences.isMetadataTrackerEnabled(service.id))
                    ) {
                        track to service
                    } else {
                        null
                    }
                }
        // 8SIX -->
        val anonymous =
            if (trackPreferences.metadataAnonymousTrackers().get()) {
                findUntracked(manga, tracked) { service ->
                    service.supportsMetadata && (!onlyEnabled || trackPreferences.isMetadataTrackerEnabled(service.id))
                }
            } else {
                emptyList()
            }
        return (tracked + anonymous)
            // 8SIX <--
            .sortedBy { (_, service) ->
                when {
                    service.id == preferred -> -1
                    else -> priority.indexOf(service).let { if (it < 0) priority.size else it }
                }
            }
    }

    // 8SIX -->

    /**
     * The trackers that work without an account and [manga] isn't tracked with, each with the entry whose title is the
     * manga's. Entries are only taken on an exact title match so another series' details are never synced.
     */
    private suspend fun findUntracked(
        manga: Manga,
        tracked: List<Pair<Track, TrackService>>,
        wanted: (TrackService) -> Boolean,
    ): List<Pair<Track, TrackService>> {
        if (manga.isLocal()) return emptyList()
        val services =
            trackManager.services.filter { service ->
                service.supportsAnonymousMetadata &&
                    (!manga.isNovel || service.supportsNovels) &&
                    tracked.none { it.second.id == service.id } &&
                    wanted(service)
            }
        if (services.isEmpty()) return emptyList()
        val titles = listOf(manga.title, manga.originalTitle).map(::normalizeTitle).filter { it.isNotEmpty() }.toSet()
        if (titles.isEmpty()) return emptyList()
        return coroutineScope {
            services
                .map { service ->
                    async {
                        val key = "${manga.id ?: manga.url}:${service.id}"
                        val match =
                            anonymousMatches.getOrPut(key) {
                                try {
                                    service
                                        .search(manga.originalTitle, manga.isNovel)
                                        .firstOrNull { normalizeTitle(it.title) in titles }
                                        ?.also { it.sync_id = service.id }
                                        .let(::Match)
                                } catch (e: Exception) {
                                    if (e is CancellationException) throw e
                                    Timber.w(e, "Could not search ${service.id} for ${manga.title}")
                                    // Not cached, so it's tried again next time
                                    return@async null
                                }
                            }
                        match.value?.let { it to service }
                    }
                }.awaitAll()
                .filterNotNull()
        }
    }

    /**
     * The entries of [manga] on the trackers that recommend other series, in [TrackManager.metadataOrder] order: the
     * ones it's tracked with, and the ones found by its title on trackers that need no account.
     */
    suspend fun recommendationSources(manga: Manga): List<Pair<Track, TrackService>> {
        val priority = trackManager.metadataOrder()
        val tracked =
            db.getTracks(manga).executeOnIO().mapNotNull { track ->
                trackManager.getService(track.sync_id)?.takeIf { it.supportsRecommendations }?.let { track to it }
            }
        val found = findUntracked(manga, tracked) { it.supportsRecommendations }
        return (tracked + found).sortedBy { (_, service) -> priority.indexOf(service).let { if (it < 0) priority.size else it } }
    }

    /** A search result, or that there was none; a map can't hold null. */
    private class Match(
        val value: TrackSearch?,
    )

    private fun normalizeTitle(title: String) = title.lowercase().filter { it.isLetterOrDigit() }
    // 8SIX <--

    /** The fields that are allowed to be synced. */
    fun enabledFields() = Field.fromKeys(trackPreferences.metadataSyncFields().get())

    /** The fields a tracker may provide: the ones that are synced at all, and that the user allowed for this tracker. */
    fun fieldsOf(service: TrackService): Set<Field> =
        enabledFields() intersect Field.fromKeys(trackPreferences.metadataTrackerFields(service.id).get())

    /**
     * The details a single tracker has.
     *
     * @param perTracker only the details the user allowed for this tracker. Not when the tracker was picked by hand, then
     *   everything that's synced at all is taken.
     */
    suspend fun fetch(
        track: Track,
        service: TrackService,
        perTracker: Boolean = false,
    ): TrackMangaMetadata =
        service
            .getMangaMetadata(track)
            .filter(if (perTracker) fieldsOf(service) else enabledFields())
            .withCoverSource(service.id)

    /**
     * The details of every tracker of [manga] combined: the first tracker that has a detail provides it, see
     * [MetadataCombiner]. Trackers the user turned off are left out, and each one only provides what it was allowed to.
     * The cover is then chosen as set in [TrackPreferences.metadataCoverSelection].
     *
     * @throws Exception if no tracker could be asked, with what went wrong.
     */
    suspend fun fetchAll(manga: Manga): TrackMangaMetadata {
        val sources = getSources(manga, onlyEnabled = true)
        if (sources.isEmpty()) throw Exception(Injekt.get<Application>().getString(R.string.no_tracker_provides_details))

        val wanted = enabledFields()
        val bestCover = trackPreferences.metadataCoverSelection().get() == TrackPreferences.COVER_BEST_QUALITY
        val result =
            MetadataCombiner.combine(
                sources = sources.map { MetadataCombiner.Source(it, fieldsOf(it.second)) },
                wanted = wanted,
                fillGaps = trackPreferences.metadataFillGaps().get(),
                wantAllCovers = bestCover,
                idOf = { it.second.id },
                fetch = { (track, service) -> fetch(track, service, perTracker = true) },
            )
        val failures = result.failures.map { (id, message) -> "${trackManager.getService(id)?.let(::networkName)}: $message" }

        val merged = result.metadata ?: throw Exception(failures.joinToString("; "))
        val withCover = if (bestCover && Field.COVER in wanted) chooseBestCover(merged) else merged
        return withCover.copy(warnings = withCover.warnings + failures)
    }

    /**
     * Sets the cover to the best of those the trackers offered, see [CoverChooser]. The size of the ones that were
     * offered without it is read from the start of the image.
     */
    suspend fun chooseBestCover(metadata: TrackMangaMetadata): TrackMangaMetadata {
        val best = CoverChooser.choose(metadata.coverCandidates(), ::measureImage) ?: return metadata
        return metadata.copy(coverUrl = best.url)
    }

    /** The size of an image, read from the first bytes of it so it doesn't have to be downloaded to be compared. */
    suspend fun measureImage(url: String): Pair<Int, Int>? {
        val size =
            imageSizes.getOrPut(url) {
                try {
                    withIOContext {
                        network.client
                            .newCall(GET(url, headers = Headers.headersOf("Range", "bytes=0-$MEASURE_BYTES")))
                            .await()
                            .use { response ->
                                if (!response.isSuccessful) return@use UNKNOWN_SIZE
                                val buffer = ByteArray(MEASURE_BYTES)
                                var read = 0
                                val input = response.body.byteStream()
                                // The server may ignore the range and send everything, so only this much is taken
                                while (read < buffer.size) {
                                    val n = input.read(buffer, read, buffer.size - read)
                                    if (n < 0) break
                                    read += n
                                }
                                ImageDimensions.parse(buffer.copyOf(read)) ?: UNKNOWN_SIZE
                            }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Timber.w(e, "Could not measure the cover $url")
                    UNKNOWN_SIZE
                }
            }
        return size.takeIf { it != UNKNOWN_SIZE }
    }

    // TrackService only has a string resource for its name, which needs a context
    private fun networkName(service: TrackService) = Injekt.get<Application>().getString(service.nameRes())

    /** The tags a manga should have after syncing [metadata], or null to leave them. */
    fun tagsFor(
        existing: List<String>,
        metadata: TrackMangaMetadata,
    ): List<String>? =
        MetadataApply.mergeTags(
            existing = existing,
            incoming = metadata.tags,
            seriesType = metadata.seriesType,
            mode = trackPreferences.metadataTagsMode().get(),
            addSeriesTypeTag = trackPreferences.metadataSeriesTypeTag().get(),
        )

    /** The description of [metadata], with the other titles under it if the user wants them. */
    fun descriptionFor(metadata: TrackMangaMetadata): String? =
        MetadataApply.description(metadata.description, metadata.alternativeTitles, trackPreferences.metadataAlternativeTitles().get())

    /**
     * Applies [metadata] to the custom info and cover of [manga].
     *
     * @param overwrite replace details the user changed. If false only details that are still the source's are replaced.
     * @return the details that were changed.
     */
    suspend fun apply(
        manga: Manga,
        metadata: TrackMangaMetadata,
        overwrite: Boolean,
    ): Set<Field> {
        if (manga.isLocal()) return emptySet()
        val id = manga.id ?: return emptySet()
        val custom = customMangaManager.getCustomInfo(manga)
        val changed = mutableSetOf<Field>()

        fun text(
            field: Field,
            incoming: String?,
            current: String?,
        ): String? {
            val value = incoming?.trim()?.takeIf { it.isNotEmpty() }
            return if (value != null && (overwrite || current == null) && value != current) {
                changed += field
                value
            } else {
                current
            }
        }

        val title = text(Field.TITLE, metadata.title, custom?.title)
        val author = text(Field.AUTHORS, metadata.authors, custom?.author)
        val artist = text(Field.ARTISTS, metadata.artists, custom?.artist)
        val description = text(Field.DESCRIPTION, descriptionFor(metadata), custom?.description)

        var genre: Array<String>? = custom?.genre
        if (Field.TAGS in enabledFields() && (overwrite || genre == null)) {
            tagsFor(manga.getGenres().orEmpty(), metadata)?.let { tags ->
                // The same as the source has isn't an edit
                if (tags.joinToString(", ") != manga.originalGenre && tags != genre?.toList()) {
                    genre = tags.toTypedArray()
                    changed += Field.TAGS
                }
            }
        }

        var status = custom?.status
        if (metadata.status != null &&
            (overwrite || status == null) &&
            metadata.status != manga.originalStatus &&
            metadata.status != status
        ) {
            status = metadata.status
            changed += Field.STATUS
        }

        customMangaManager.saveMangaInfo(CustomMangaManager.MangaJson(id, title, author, artist, description, genre, status))

        // A cover is only kept for library entries
        val coverUrl = metadata.coverUrl
        if (coverUrl != null && manga.favorite && (overwrite || !coverCache.getCustomCoverFile(manga).exists())) {
            val context = Injekt.get<Application>()
            downloadCover(context, coverUrl)?.let { uri ->
                context.contentResolver.openInputStream(uri)?.let {
                    coverCache.setCustomCoverToCache(manga, it)
                    changed += Field.COVER
                }
            }
        }
        return changed
    }

    /** Downloads [url] to the cache so it can be used like a picked cover image. */
    suspend fun downloadCover(
        context: Context,
        url: String,
    ): Uri? =
        withIOContext {
            // One file per cover so the picker can show each of them without the image cache mixing them up
            val file = File(context.cacheDir, "tracker_cover_${url.hashCode()}")
            network.client
                .newCall(GET(url))
                .awaitSuccess()
                .use { response ->
                    response.body.byteStream().use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    }
                }
            file.toUri()
        }
}
