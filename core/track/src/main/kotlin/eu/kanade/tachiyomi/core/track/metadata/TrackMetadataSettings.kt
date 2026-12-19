package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field

/**
 * What J2K's tracker details settings say about syncing details from trackers to a work. The defaults are J2K's.
 *
 * [trackers] are the trackers in the order they are asked in, keyed by id, each with whether it is used.
 * [trackerFields] limits what a tracker may provide; a tracker missing from it may provide every [fields] entry.
 */
data class TrackMetadataSettings(
    val fields: Set<Field> = Field.entries.toSet(),
    val trackers: List<OrderedSelection.Item> = TrackMetadataOrders.trackers(value = ""),
    val trackerFields: Map<Int, Set<Field>> = emptyMap(),
    val isFillingGaps: Boolean = true,
    val isUsingAnonymousTrackers: Boolean = true,
    val isPickingBestCover: Boolean = true,
    val tagsMode: String = MetadataApply.TAGS_REPLACE,
    val isAddingSeriesTypeTag: Boolean = true,
    val isAppendingAlternativeTitles: Boolean = false,
    val isOverwritingEdits: Boolean = false,
    val isSyncingOnLink: Boolean = false,
    val isSyncingOnRefresh: Boolean = false,
)

/** The tracker ids in the order the user set; trackers not in it come after them. */
val TrackMetadataSettings.trackerOrder: List<Int>
    get() = trackers.mapNotNull { it.key.toIntOrNull() }

/** Whether details are taken from [syncId]. A tracker the order doesn't know, like an enhanced one, is used. */
fun TrackMetadataSettings.isTrackerEnabled(syncId: Int): Boolean =
    trackers.firstOrNull { it.key == syncId.toString() }?.isEnabled ?: true

/** The details [syncId] may provide: the ones synced at all that the user allowed for it. */
fun TrackMetadataSettings.fieldsOf(syncId: Int): Set<Field> = fields intersect (trackerFields[syncId] ?: fields)
