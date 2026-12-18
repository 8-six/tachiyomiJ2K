package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.preferences.PreferenceStore
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions

/** J2K's single choices from before its ordered lists, which seed each order until the user saves one. */
internal fun PreferenceStore.trackerDetailsLegacy(): TrackerDetailsOrders.Legacy =
    TrackerDetailsOrders.Legacy(
        preferredTracker =
            getString(key = TrackPreferenceKeys.PREFERRED_METADATA_TRACKER, defaultValue = "").get().toIntOrNull(),
        isTrackerEnabled = { id ->
            getBoolean(key = TrackPreferenceKeys.metadataTrackerEnabled(id), defaultValue = true).get()
        },
        titleStyle = getString(key = TrackPreferenceKeys.TITLE_STYLE, defaultValue = "").get().ifEmpty { null },
        mangaBakaTitleLanguage =
            choice(
                key = TrackPreferenceKeys.MANGABAKA_TITLE_LANGUAGE,
                none = TrackPreferenceKeys.AUTO,
            ),
        mangaBakaCoverLanguage =
            choice(key = TrackPreferenceKeys.MANGABAKA_COVER_LANGUAGE, none = MangaBakaMetadataOptions.LANGUAGE_ANY),
    )

// A single choice, unless it is the one that meant "no choice".
private fun PreferenceStore.choice(
    key: String,
    none: String,
): String? = getString(key = key, defaultValue = none).get().takeUnless { it == none || it.isEmpty() }
