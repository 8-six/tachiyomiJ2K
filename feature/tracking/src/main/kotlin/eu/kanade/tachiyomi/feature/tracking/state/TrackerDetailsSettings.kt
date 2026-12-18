package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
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
) {
    /** The fields that are synced, all of them when none is picked. */
    val syncedFields: Set<TrackWorkMetadata.Field>
        get() = TrackWorkMetadata.Field.fromKeys(fields)
}

fun TrackerDetailsSettings.isEnabled(option: TrackerDetailsSwitch): Boolean = option in enabled
