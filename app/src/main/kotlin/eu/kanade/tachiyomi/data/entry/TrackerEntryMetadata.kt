package eu.kanade.tachiyomi.data.entry

import android.graphics.BitmapFactory
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.MetadataLookup
import eu.kanade.tachiyomi.core.track.metadata.MetadataSyncResult
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryDetailsService
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupOffer
import eu.kanade.tachiyomi.feature.manga.state.EntryMetadata
import eu.kanade.tachiyomi.feature.manga.state.EntrySyncResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InputStream
import java.util.logging.Level
import java.util.logging.Logger

private const val MEASURED_BYTES = 65_536

/**
 * The details screen's trackers, over [TrackMetadataSync] and the trackers' update. None of these calls throws for a
 * tracker's failure, so the editor and the screen always go on.
 */
internal class TrackerEntryMetadata(
    private val metadata: TrackMetadataSync,
    private val tracking: LibraryTrackSync,
    private val ioDispatcher: CoroutineDispatcher,
    private val client: OkHttpClient,
    private val coverLanguages: () -> List<String>,
) : EntryMetadata {
    private val logger = Logger.getLogger(TrackerEntryMetadata::class.java.name)

    override suspend fun lookup(key: WorkKey): EntryLookup =
        attempt("look up details") { metadata.lookup(key).toEntryLookup().copy(coverLanguages = coverLanguages()) }
            ?: EntryLookup(isFailed = true)

    // As J2K, only the start of the picture is read: enough for its header. A server may ignore the range.
    override suspend fun coverSize(url: String): Pair<Int, Int>? =
        attempt("measure a cover") {
            val request =
                Request
                    .Builder()
                    .url(url)
                    .header(name = "Range", value = "bytes=0-$MEASURED_BYTES")
                    .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body.byteStream().use(::pictureSize) else null
            }
        }

    override suspend fun cover(url: String): CoverChange =
        attempt("load a cover") {
            val (cover, problem) = metadata.loadCover(url)

            problem?.let { reason -> logger.warning("A cover was not loaded: $reason") }
            cover
        } ?: CoverChange.Keep

    override suspend fun services(key: WorkKey): List<EntryDetailsService> =
        attempt("list the services") {
            metadata.sources(key).map { (_, service) -> EntryDetailsService(id = service.id, name = service.name) }
        }.orEmpty()

    override suspend fun sync(key: WorkKey): EntrySyncResult =
        when (val result = attempt("sync details") { metadata.sync(key = key, overwrite = true) }) {
            MetadataSyncResult.NoSources -> {
                EntrySyncResult.NO_SOURCES
            }

            null, is MetadataSyncResult.Failed -> {
                EntrySyncResult.FAILED
            }

            is MetadataSyncResult.Synced -> {
                result.warnings.forEach { reason -> logger.warning("Details synced in part: $reason") }

                when {
                    result.isCoverMissed -> EntrySyncResult.SYNCED_WITHOUT_COVER
                    result.changed.isEmpty() -> EntrySyncResult.UNCHANGED
                    else -> EntrySyncResult.SYNCED
                }
            }
        }

    override suspend fun follow(
        key: WorkKey,
        onAsked: () -> Unit,
    ): Boolean {
        val result = attempt("follow the trackers") { metadata.syncOnPull(key = key, onAsked = onAsked) }

        return result is MetadataSyncResult.Synced && result.changed.isNotEmpty()
    }

    override suspend fun refreshTracking(key: WorkKey): Boolean =
        attempt("refresh tracking") { tracking.refresh(key) } != null

    @Suppress("TooGenericExceptionCaught") // A tracker's broken answer must not close the screen.
    private suspend fun <T : Any> attempt(
        action: String,
        call: suspend () -> T?,
    ): T? =
        withContext(ioDispatcher) {
            try {
                call()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Failed to $action", e)
                null
            }
        }
}

private fun MetadataLookup.toEntryLookup(): EntryLookup =
    EntryLookup(
        fields = metadata?.toFields() ?: EntryLookupFields(),
        covers =
            covers.map { cover ->
                EntryCoverChoice(
                    url = cover.url,
                    service = names[cover.source].orEmpty(),
                    width = cover.width,
                    height = cover.height,
                    type = cover.type,
                    index = cover.index,
                    language = cover.language,
                    note = cover.note,
                )
            },
        bestCoverUrl = bestCoverUrl,
        offers =
            offers.map { (id, details) ->
                EntryLookupOffer(service = names[id].orEmpty(), fields = details.toFields())
            },
        failures = failures,
    )

// A blank answer says nothing, so it never empties a field.
private fun TrackWorkMetadata.toFields(): EntryLookupFields =
    EntryLookupFields(
        title = title.takeUnless { it.isNullOrBlank() },
        author = authors.takeUnless { it.isNullOrBlank() },
        artist = artists.takeUnless { it.isNullOrBlank() },
        description = description.takeUnless { it.isNullOrBlank() },
        status = status,
        genres = tags.takeUnless { it.isNullOrEmpty() },
    )

private fun pictureSize(input: InputStream): Pair<Int, Int>? {
    val buffer = ByteArray(MEASURED_BYTES)
    var read = 0

    while (read < buffer.size) {
        val count = input.read(buffer, read, buffer.size - read)

        if (count < 0) break
        read += count
    }

    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }

    BitmapFactory.decodeByteArray(buffer, 0, read, options)

    return if (options.outWidth > 0 && options.outHeight > 0) options.outWidth to options.outHeight else null
}
