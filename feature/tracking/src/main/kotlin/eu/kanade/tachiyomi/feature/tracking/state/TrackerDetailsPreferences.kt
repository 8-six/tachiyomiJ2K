package eu.kanade.tachiyomi.feature.tracking.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataOrders
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata

/** Reads and writes the tracker details under J2K's keys, so they carry over in backups both ways. */
@Inject
@Suppress("TooManyFunctions") // One setter per option of the screen, and the preferences they share.
class TrackerDetailsPreferences(
    preferences: Preferences,
) {
    private val store = preferences.store
    private val fields = store.getStringSet(key = TrackPreferenceKeys.METADATA_SYNC_FIELDS, defaultValue = emptySet())

    private val coverSelection =
        store.getString(
            key = TrackPreferenceKeys.METADATA_COVER_SELECTION,
            defaultValue = TrackPreferenceKeys.COVER_BEST_QUALITY,
        )

    private val tagsMode =
        store.getString(key = TrackPreferenceKeys.METADATA_TAGS_MODE, defaultValue = MetadataApply.TAGS_REPLACE)

    private val minTagRank =
        store
            .getInt(key = TrackPreferenceKeys.ANILIST_MIN_TAG_RANK, defaultValue = MetadataOptions.DEFAULT_MIN_TAG_RANK)

    private val mangaBakaCoverMode =
        store.getString(
            key = TrackPreferenceKeys.MANGABAKA_COVER_MODE,
            defaultValue = MangaBakaMetadataOptions.COVER_LATEST,
        )

    private val mangaBakaCoverType =
        store.getString(
            key = TrackPreferenceKeys.MANGABAKA_COVER_TYPE,
            defaultValue = MangaBakaMetadataOptions.COVER_TYPE_ANY,
        )

    private val mangaBakaTagCategories =
        store.getStringSet(key = TrackPreferenceKeys.MANGABAKA_TAG_CATEGORIES, defaultValue = emptySet())

    fun read(): TrackerDetailsSettings {
        val legacy = store.trackerDetailsLegacy()

        return TrackerDetailsSettings(
            enabled = TrackerDetailsSwitch.entries.filter { switch(it).get() }.toSet(),
            fields = fields.get(),
            coverSelection = coverSelection.get(),
            tagsMode = tagsMode.get(),
            minTagRank = minTagRank.get(),
            orders =
                TrackerDetailsOrder.entries.associateWith {
                    TrackerDetailsOrders.decode(order = it, value = order(it).get(), legacy = legacy)
                },
            orderDefaults = TrackerDetailsOrders.defaults(legacy),
            mangaBaka =
                MangaBakaDetails(
                    coverMode = mangaBakaCoverMode.get(),
                    coverType = mangaBakaCoverType.get(),
                    tagCategories = mangaBakaTagCategories.get(),
                ),
            trackerFields =
                TrackMetadataOrders.TRACKER_PRIORITY.associateWith { id -> trackerFields(id).get() },
        )
    }

    fun setEnabled(
        option: TrackerDetailsSwitch,
        isEnabled: Boolean,
    ) {
        switch(option).set(isEnabled)
    }

    fun setFields(keys: Set<String>) {
        fields.set(stored(keys))
    }

    fun setTrackerFields(
        syncId: Int,
        keys: Set<String>,
    ) {
        trackerFields(syncId).set(stored(keys))
    }

    fun setCoverSelection(value: String) {
        coverSelection.set(value)
    }

    fun setTagsMode(value: String) {
        tagsMode.set(value)
    }

    fun setMinTagRank(value: Int) {
        minTagRank.set(value.coerceIn(minimumValue = 0, maximumValue = MAX_TAG_RANK))
    }

    /** Stores [items] as J2K does; fewer than [TrackerDetailsOrder.minEnabled] entries on is not saved. */
    fun setOrder(
        order: TrackerDetailsOrder,
        items: List<OrderedSelection.Item>,
    ) {
        if (items.count { it.isEnabled } >= order.minEnabled) order(order).set(OrderedSelection.encode(items))
    }

    fun setMangaBaka(details: MangaBakaDetails) {
        mangaBakaCoverMode.set(details.coverMode)
        mangaBakaCoverType.set(details.coverType)
        // Every group picked is stored as none, which J2K reads as all.
        val isAll = MangaBakaMetadataOptions.TAG_CATEGORIES.all { it in details.tagCategories }

        mangaBakaTagCategories.set(if (isAll) emptySet() else details.tagCategories)
    }

    /** Forgets every option, so each reads as its default again. */
    fun restoreDefaults() {
        store.removeAll(
            setOf(fields, coverSelection, tagsMode, minTagRank)
                .plus(setOf(mangaBakaCoverMode, mangaBakaCoverType, mangaBakaTagCategories))
                .mapTo(mutableSetOf()) { it.key() } +
                TrackerDetailsSwitch.entries.map { it.key } +
                TrackerDetailsOrder.entries.map { it.key } +
                TrackMetadataOrders.TRACKER_PRIORITY.map(TrackPreferenceKeys::metadataTrackerFields),
        )
    }

    // Every field picked is stored as none, which is how J2K stores "all".
    private fun stored(keys: Set<String>): Set<String> =
        if (TrackWorkMetadata.Field.entries.all { it.key in keys }) emptySet() else keys

    private fun trackerFields(syncId: Int) =
        store.getStringSet(key = TrackPreferenceKeys.metadataTrackerFields(syncId), defaultValue = emptySet())

    private fun switch(option: TrackerDetailsSwitch) =
        store.getBoolean(key = option.key, defaultValue = option.isEnabledByDefault)

    private fun order(order: TrackerDetailsOrder) = store.getString(key = order.key, defaultValue = "")

    companion object {
        const val MAX_TAG_RANK = 90
        const val TAG_RANK_STEP = 10
    }
}
