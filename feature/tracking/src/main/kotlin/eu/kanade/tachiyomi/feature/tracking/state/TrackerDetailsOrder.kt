package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys

/**
 * The ordered lists of J2K's tracker details, each stored as an `OrderedSelection` under its J2K [key].
 * The [dialog] reorders it, unless the page itself does. [minEnabled] is how many entries must stay on: the trackers
 * and cover languages may all be off.
 */
enum class TrackerDetailsOrder(
    val key: String,
    val dialog: TrackerDetailsDialog?,
    val minEnabled: Int,
) {
    TRACKERS(TrackPreferenceKeys.METADATA_TRACKER_ORDER, null, 0),
    TITLES(TrackPreferenceKeys.TITLE_ORDER, TrackerDetailsDialog.TITLE_ORDER, 1),
    MANGABAKA_TITLES(TrackPreferenceKeys.MANGABAKA_TITLE_ORDER, TrackerDetailsDialog.MANGABAKA_TITLE_ORDER, 1),
    MANGABAKA_COVER_LANGUAGES(
        TrackPreferenceKeys.MANGABAKA_COVER_LANGUAGE_ORDER,
        TrackerDetailsDialog.MANGABAKA_COVER_LANGUAGES,
        0,
    ),
    ;

    companion object {
        fun forDialog(dialog: TrackerDetailsDialog): TrackerDetailsOrder? = entries.firstOrNull { it.dialog == dialog }
    }
}
