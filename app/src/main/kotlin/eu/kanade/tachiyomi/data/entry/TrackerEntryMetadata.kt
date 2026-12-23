package eu.kanade.tachiyomi.data.entry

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
import java.util.logging.Level
import java.util.logging.Logger

/**
 * The details screen's trackers, over [TrackMetadataSync] and the trackers' update. None of these calls throws for a
 * tracker's failure, so the editor and the screen always go on.
 */
internal class TrackerEntryMetadata(
    private val metadata: TrackMetadataSync,
    private val tracking: LibraryTrackSync,
    private val ioDispatcher: CoroutineDispatcher,
) : EntryMetadata {
    private val logger = Logger.getLogger(TrackerEntryMetadata::class.java.name)

    override suspend fun lookup(key: WorkKey): EntryLookup =
        attempt("look up details") { metadata.lookup(key).toEntryLookup() } ?: EntryLookup(isFailed = true)

    override suspend fun cover(url: String): CoverChange =
        attempt("load a cover") { metadata.loadCover(url) } ?: CoverChange.Keep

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
                if (result.changed.isEmpty()) EntrySyncResult.UNCHANGED else EntrySyncResult.SYNCED
            }
        }

    override suspend fun refreshTracking(key: WorkKey): Boolean =
        attempt("refresh tracking") { tracking.refresh(key) } != null

    @Suppress("TooGenericExceptionCaught") // A tracker's broken answer must not close the screen.
    private suspend fun <T : Any> attempt(
        action: String,
        call: suspend () -> T,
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
