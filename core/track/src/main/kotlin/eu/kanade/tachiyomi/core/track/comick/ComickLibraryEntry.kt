package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.Track
import kotlinx.serialization.Serializable

/** A library entry, as ComicK answers a read or an update of it. */
@Serializable
internal data class ComickLibraryEntry(
    val data: ComickLibraryEntryItem,
) {
    /** The entry as a track of [syncId]. Ratings imported from elsewhere can have decimals, rounded when written. */
    fun toTrack(syncId: Int): Track =
        Track(
            syncId = syncId,
            mediaId = data.hid.asHidToLong(),
            title = data.title,
            status = data.status.fromApiListStatus(),
            lastChapterRead = data.progress?.number?.toFloatOrNull() ?: 0f,
            score = data.rating?.toFloat() ?: 0f,
        )
}
