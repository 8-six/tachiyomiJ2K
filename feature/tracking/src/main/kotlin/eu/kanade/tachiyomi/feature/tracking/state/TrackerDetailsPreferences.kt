package eu.kanade.tachiyomi.feature.tracking.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata

/** Reads and writes the tracker details under J2K's keys, so they carry over in backups both ways. */
@Inject
class TrackerDetailsPreferences(
    preferences: Preferences,
) {
    private val store = preferences.store

    fun read(): TrackerDetailsSettings =
        TrackerDetailsSettings(
            enabled = TrackerDetailsSwitch.entries.filter { switch(it).get() }.toSet(),
            fields = fields().get(),
            coverSelection = coverSelection().get(),
            tagsMode = tagsMode().get(),
            minTagRank = minTagRank().get(),
        )

    fun setEnabled(
        option: TrackerDetailsSwitch,
        isEnabled: Boolean,
    ) {
        switch(option).set(isEnabled)
    }

    fun setFields(keys: Set<String>) {
        // Every field picked is stored as none, which is how J2K stores "all".
        val isAll = TrackWorkMetadata.Field.entries.all { it.key in keys }

        fields().set(if (isAll) emptySet() else keys)
    }

    fun setCoverSelection(value: String) {
        coverSelection().set(value)
    }

    fun setTagsMode(value: String) {
        tagsMode().set(value)
    }

    fun setMinTagRank(value: Int) {
        minTagRank().set(value.coerceIn(minimumValue = 0, maximumValue = MAX_TAG_RANK))
    }

    private fun switch(option: TrackerDetailsSwitch) =
        store.getBoolean(key = option.key, defaultValue = option.isEnabledByDefault)

    private fun fields() = store.getStringSet(key = TrackPreferenceKeys.METADATA_SYNC_FIELDS, defaultValue = emptySet())

    private fun coverSelection() =
        store.getString(
            key = TrackPreferenceKeys.METADATA_COVER_SELECTION,
            defaultValue = TrackPreferenceKeys.COVER_BEST_QUALITY,
        )

    private fun tagsMode() =
        store.getString(key = TrackPreferenceKeys.METADATA_TAGS_MODE, defaultValue = MetadataApply.TAGS_REPLACE)

    private fun minTagRank() =
        store
            .getInt(key = TrackPreferenceKeys.ANILIST_MIN_TAG_RANK, defaultValue = MetadataOptions.DEFAULT_MIN_TAG_RANK)

    companion object {
        const val MAX_TAG_RANK = 90
        const val TAG_RANK_STEP = 10
    }
}
