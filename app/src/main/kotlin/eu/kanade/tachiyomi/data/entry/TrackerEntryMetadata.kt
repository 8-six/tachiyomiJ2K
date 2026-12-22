package eu.kanade.tachiyomi.data.entry

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.MetadataSyncResult
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryDetailsService
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.EntryMetadata
import eu.kanade.tachiyomi.feature.manga.state.EntrySyncResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

/** The details screen's trackers, over [TrackMetadataSync] and the trackers' update. */
internal class TrackerEntryMetadata(
    private val metadata: TrackMetadataSync,
    private val tracking: LibraryTrackSync,
    private val ioDispatcher: CoroutineDispatcher,
) : EntryMetadata {
    override suspend fun lookup(key: WorkKey): EntryLookup =
        withContext(ioDispatcher) {
            try {
                val found = metadata.lookup(key)

                EntryLookup(
                    fields = found.metadata?.let(::fields) ?: EntryLookupFields(),
                    covers =
                        found.covers.map { cover ->
                            EntryCoverChoice(
                                url = cover.url,
                                service = found.names[cover.source].orEmpty(),
                                width = cover.width,
                                height = cover.height,
                                type = cover.type,
                                index = cover.index,
                                language = cover.language,
                                note = cover.note,
                            )
                        },
                    failures = found.failures,
                )
            } catch (e: IOException) {
                EntryLookup(failures = listOfNotNull(e.message))
            }
        }

    private fun fields(work: TrackWorkMetadata) =
        EntryLookupFields(
            title = work.title,
            author = work.authors,
            artist = work.artists,
            description = work.description,
            status = work.status,
            genres = work.tags,
        )

    override suspend fun cover(url: String): CoverChange = withContext(ioDispatcher) { metadata.loadCover(url) }

    override suspend fun services(key: WorkKey): List<EntryDetailsService> =
        withContext(ioDispatcher) {
            metadata.sources(key).map { (_, service) -> EntryDetailsService(id = service.id, name = service.name) }
        }

    override suspend fun sync(key: WorkKey): EntrySyncResult =
        withContext(ioDispatcher) {
            when (val result = metadata.sync(key = key, overwrite = true)) {
                MetadataSyncResult.NoSources -> {
                    EntrySyncResult.NO_SOURCES
                }

                is MetadataSyncResult.Failed -> {
                    EntrySyncResult.FAILED
                }

                is MetadataSyncResult.Synced -> {
                    if (result.changed.isEmpty()) EntrySyncResult.UNCHANGED else EntrySyncResult.SYNCED
                }
            }
        }

    override suspend fun refreshTracking(key: WorkKey) {
        withContext(ioDispatcher) { tracking.refresh(key) }
    }
}
