package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata

/** What J2K's tracker details screen shows, read from the J2K preference keys. */
@Immutable
data class TrackerDetailsSettings(
    val enabled: Set<TrackerDetailsSwitch> = TrackerDetailsSwitch.entries.filter { it.isEnabledByDefault }.toSet(),
    /** The [TrackWorkMetadata.Field] keys to sync; empty is all of them, as J2K stores it. */
    val fields: Set<String> = emptySet(),
    val coverSelection: String = TrackPreferenceKeys.COVER_BEST_QUALITY,
    val tagsMode: String = MetadataApply.TAGS_REPLACE,
    val minTagRank: Int = MetadataOptions.DEFAULT_MIN_TAG_RANK,
    /** Each ordered list as saved, or as its defaults until the user saves one. */
    val orders: Map<TrackerDetailsOrder, List<OrderedSelection.Item>> = TrackerDetailsOrders.defaults(),
    /** What Reset puts back in each ordered list. */
    val orderDefaults: Map<TrackerDetailsOrder, List<OrderedSelection.Item>> = TrackerDetailsOrders.defaults(),
    val mangaBaka: MangaBakaDetails = MangaBakaDetails(),
    /** The field keys each tracker id may provide, J2K's `tracker_metadata_fields_<id>`; none is all of them. */
    val trackerFields: Map<Int, Set<String>> = emptyMap(),
) {
    /** The fields that are synced, all of them when none is picked. */
    val syncedFields: Set<TrackWorkMetadata.Field>
        get() = TrackWorkMetadata.Field.fromKeys(fields)

    /** Whether the user changed anything that restoring the defaults would put back. */
    val isModified: Boolean
        get() =
            copy(trackerFields = trackerFields.filterValues { it.isNotEmpty() }) !=
                TrackerDetailsSettings(orders = orderDefaults, orderDefaults = orderDefaults)
}

fun TrackerDetailsSettings.isEnabled(option: TrackerDetailsSwitch): Boolean = option in enabled

fun TrackerDetailsSettings.items(order: TrackerDetailsOrder): List<OrderedSelection.Item> =
    orders[order] ?: TrackerDetailsOrders.defaults().getValue(order)
