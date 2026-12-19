package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys

/** The on/off options of J2K's tracker details screen, with their J2K keys and defaults. */
enum class TrackerDetailsSwitch(
    val key: String,
    val isEnabledByDefault: Boolean,
) {
    AUTO_SYNC(TrackPreferenceKeys.METADATA_AUTO_SYNC, false),
    ANONYMOUS_TRACKERS(TrackPreferenceKeys.METADATA_ANONYMOUS_TRACKERS, true),
    FILL_GAPS(TrackPreferenceKeys.METADATA_FILL_GAPS, true),
    SYNC_ON_REFRESH(TrackPreferenceKeys.METADATA_AUTO_SYNC_ON_REFRESH, false),
    OVERWRITE_EDITS(TrackPreferenceKeys.METADATA_OVERWRITE_EDITS, false),
    COMICK_LATEST_COVER(TrackPreferenceKeys.COMICK_LATEST_COVER, false),
    SERIES_TYPE_TAG(TrackPreferenceKeys.METADATA_SERIES_TYPE_TAG, true),
    ALTERNATIVE_TITLES(TrackPreferenceKeys.METADATA_ALTERNATIVE_TITLES, false),
    HIDE_SPOILER_TAGS(TrackPreferenceKeys.HIDE_SPOILER_TAGS, true),
    MANGABAKA_COVER_SAFE_ONLY(TrackPreferenceKeys.MANGABAKA_COVER_SAFE_ONLY, true),
    MANGABAKA_HIDE_SPOILER_TAGS(TrackPreferenceKeys.MANGABAKA_HIDE_SPOILER_TAGS, true),
    MANGABAKA_HIDE_EXPLICIT_TAGS(TrackPreferenceKeys.MANGABAKA_HIDE_EXPLICIT_TAGS, false),
}
