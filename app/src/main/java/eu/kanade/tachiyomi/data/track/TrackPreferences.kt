package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.data.preference.OrderedSelection
import eu.kanade.tachiyomi.data.preference.Preference
import eu.kanade.tachiyomi.data.preference.PreferenceStore
import eu.kanade.tachiyomi.data.track.anilist.Anilist
import eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka
import eu.kanade.tachiyomi.data.track.mangabaka.dto.MangaBakaItem
import eu.kanade.tachiyomi.data.track.metadata.MetadataApply
import eu.kanade.tachiyomi.data.track.metadata.MetadataOptions

class TrackPreferences(
    private val preferenceStore: PreferenceStore,
) {
    fun trackUsername(sync: TrackService) = preferenceStore.getString(trackUsername(sync.id), "")

    fun trackPassword(sync: TrackService) = preferenceStore.getString(trackPassword(sync.id), "")

    fun setCredentials(
        sync: TrackService,
        username: String,
        password: String,
    ) {
        trackUsername(sync).set(username)
        trackPassword(sync).set(password)
    }

    fun trackToken(sync: TrackService) = preferenceStore.getString(trackToken(sync.id), "")

    fun anilistScoreType() = preferenceStore.getString("anilist_score_type", Anilist.POINT_10)

    fun mangabakaScoreType() = preferenceStore.getString("mangabaka_score_type", MangaBaka.STEP_1)

    /** Which details are synced from trackers, see [eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata.Field]. Empty is all. */
    fun metadataSyncFields() = preferenceStore.getStringSet("tracker_metadata_sync_fields", emptySet())

    fun autoSyncMetadata() = preferenceStore.getBoolean("tracker_auto_sync_metadata", false)

    /** Also sync details whenever tracking is refreshed, not only when a tracker is added. */
    fun autoSyncMetadataOnRefresh() = preferenceStore.getBoolean("tracker_auto_sync_metadata_on_refresh", false)

    /** For automatic syncs: replace details the user edited too, instead of only filling in what's empty. */
    fun metadataOverwriteEdits() = preferenceStore.getBoolean("tracker_metadata_overwrite_edits", false)

    /** Which tracker is asked first, a tracker id or [PREFERRED_AUTO]. */
    fun preferredMetadataTracker() = preferenceStore.getString("tracker_preferred_metadata_tracker", PREFERRED_AUTO)

    // 8SIX -->

    /** Also ask the trackers that work without an account, found by the manga's title, when syncing details. */
    fun metadataAnonymousTrackers() = preferenceStore.getBoolean("tracker_metadata_anonymous_trackers", true)
    // 8SIX <--

    /** Take what a tracker doesn't have from the next ones. */
    fun metadataFillGaps() = preferenceStore.getBoolean("tracker_metadata_fill_gaps", true)

    fun metadataTagsMode() = preferenceStore.getString("tracker_metadata_tags_mode", MetadataApply.TAGS_REPLACE)

    fun metadataSeriesTypeTag() = preferenceStore.getBoolean("tracker_metadata_series_type_tag", true)

    fun metadataAlternativeTitles() = preferenceStore.getBoolean("tracker_metadata_alternative_titles", false)

    fun mangabakaTitleLanguage() = preferenceStore.getString("mangabaka_title_language", MangaBaka.LANGUAGE_AUTO)

    fun mangabakaCoverMode() = preferenceStore.getString("mangabaka_cover_mode", MangaBaka.COVER_LATEST)

    fun mangabakaCoverLanguage() = preferenceStore.getString("mangabaka_cover_language", MangaBaka.LANGUAGE_ANY)

    fun mangabakaCoverType() = preferenceStore.getString("mangabaka_cover_type", MangaBaka.COVER_TYPE_ANY)

    fun mangabakaCoverSafeOnly() = preferenceStore.getBoolean("mangabaka_cover_safe_only", true)

    /** Tag groups to keep, see [MangaBaka.TAG_GENRES] and the groups of MangaBaka's tag tree. Empty is all. */
    fun mangabakaTagCategories() = preferenceStore.getStringSet("mangabaka_tag_categories", emptySet())

    fun mangabakaHideSpoilerTags() = preferenceStore.getBoolean("mangabaka_hide_spoiler_tags", true)

    fun mangabakaHideExplicitTags() = preferenceStore.getBoolean("mangabaka_hide_explicit_tags", false)

    /** How titles from AniList, MyAnimeList and Kitsu are picked, see [MetadataOptions]. */
    fun trackerTitleStyle() = preferenceStore.getString("tracker_title_style", MetadataOptions.TITLE_AUTO)

    fun trackerHideSpoilerTags() = preferenceStore.getBoolean("tracker_hide_spoiler_tags", true)

    /** AniList only: how relevant (0 to 100) a tag must be to be kept. */
    fun anilistMinTagRank() = preferenceStore.getInt("anilist_min_tag_rank", 50)

    /** Whether details of this tracker are used when syncing details, on its own and combined with the other trackers. */
    fun metadataTrackerEnabled(trackerId: Int) = preferenceStore.getBoolean("tracker_metadata_enabled_$trackerId", true)

    /** Which details this tracker provides, empty is all of them. Lets one tracker only be the source of the cover, say. */
    fun metadataTrackerFields(trackerId: Int) = preferenceStore.getStringSet("tracker_metadata_fields_$trackerId", emptySet())

    /** How the cover is chosen when several trackers have one, [COVER_BEST_QUALITY] or [COVER_FIRST_TRACKER]. */
    fun metadataCoverSelection() = preferenceStore.getString("tracker_metadata_cover_selection", COVER_BEST_QUALITY)

    /** ComicK has the covers of the volumes too, use the latest one instead of the cover of the series. */
    fun comickLatestCover() = preferenceStore.getBoolean("comick_latest_cover", false)

    fun metadataOptions() =
        MetadataOptions(
            titleStyle = trackerTitleStyle().get(),
            // 8SIX -->
            titleOrder = trackerTitleOrder(),
            // 8SIX <--
            hideSpoilerTags = trackerHideSpoilerTags().get(),
            minTagRank = anilistMinTagRank().get(),
            comickLatestCover = comickLatestCover().get(),
        )

    // 8SIX -->

    /** The order trackers are asked for details in and which are used, see [OrderedSelection]. */
    fun metadataTrackerOrder() = preferenceStore.getString("tracker_metadata_order", "")

    /** The trackers for details in order, by id, from the preferred tracker and per-tracker switches until changed. */
    fun metadataTrackerItems(
        priority: List<Int>,
        value: String = metadataTrackerOrder().get(),
    ): List<OrderedSelection.Item> {
        val preferred = preferredMetadataTracker().get().toIntOrNull()
        return OrderedSelection.decode(
            value,
            priority.map { it.toString() },
            OrderedSelection.Defaults(
                order = listOfNotNull(preferred?.toString()) + priority.map { it.toString() },
                enabled = priority.filter { metadataTrackerEnabled(it).get() }.map { it.toString() }.toSet(),
            ),
        )
    }

    /** Whether details are taken from this tracker. Trackers added after the order was saved are used. */
    fun isMetadataTrackerEnabled(trackerId: Int): Boolean {
        val value = metadataTrackerOrder().get()
        if (value.isBlank()) return metadataTrackerEnabled(trackerId).get()
        val id = trackerId.toString()
        val entries = value.split(',')
        return when {
            id in entries -> true
            "!$id" in entries -> false
            else -> true
        }
    }

    /** MangaBaka's title languages in order, see [OrderedSelection]. */
    fun mangabakaTitleOrder() = preferenceStore.getString("mangabaka_title_order", "")

    fun mangabakaTitleItems(value: String = mangabakaTitleOrder().get()): List<OrderedSelection.Item> {
        val old = mangabakaTitleLanguage().get().takeIf { it != MangaBaka.LANGUAGE_AUTO }
        return OrderedSelection.decode(
            value,
            MangaBaka.TITLE_CHOICES,
            OrderedSelection.Defaults(
                order = listOfNotNull(old) + MangaBakaItem.TITLE_PRIORITIES,
                enabled = MangaBakaItem.TITLE_PRIORITIES.toSet() + listOfNotNull(old),
            ),
        )
    }

    /** The title languages MangaBaka's title is looked for in, first to last. */
    fun mangabakaTitleLanguages() = mangabakaTitleItems().filter { it.enabled }.map { it.key }

    /** The title styles of the other trackers in order, see [OrderedSelection]. */
    fun trackerTitleOrderPref() = preferenceStore.getString("tracker_title_order", "")

    fun trackerTitleItems(value: String = trackerTitleOrderPref().get()): List<OrderedSelection.Item> {
        val all = MetadataOptions.orderFor(MetadataOptions.TITLE_AUTO)
        return OrderedSelection.decode(
            value,
            all,
            OrderedSelection.Defaults(order = MetadataOptions.orderFor(trackerTitleStyle().get()), enabled = all.toSet()),
        )
    }

    fun trackerTitleOrder() = trackerTitleItems().filter { it.enabled }.map { it.key }

    /** The languages MangaBaka's covers are looked for in, see [OrderedSelection]; none on means any language. */
    fun mangabakaCoverLanguageOrder() = preferenceStore.getString("mangabaka_cover_language_order", "")

    fun mangabakaCoverLanguageItems(value: String = mangabakaCoverLanguageOrder().get()): List<OrderedSelection.Item> {
        val old = mangabakaCoverLanguage().get().takeIf { it != MangaBaka.LANGUAGE_ANY }
        return OrderedSelection.decode(
            value,
            MangaBaka.COVER_LANGUAGE_CHOICES,
            OrderedSelection.Defaults(order = listOfNotNull(old) + MangaBaka.COVER_LANGUAGE_CHOICES, enabled = setOfNotNull(old)),
        )
    }

    fun mangabakaCoverLanguages() = mangabakaCoverLanguageItems().filter { it.enabled }.map { it.key }
    // 8SIX <--

    fun autoUpdateTrack() = preferenceStore.getBoolean("pref_auto_update_manga_sync_key", true)

    companion object {
        const val PREFERRED_AUTO = "auto"

        /** The cover with the most pixels, of all the trackers that provide one. */
        const val COVER_BEST_QUALITY = "quality"

        /** The cover of the first tracker that has one, in the order the trackers are asked in. */
        const val COVER_FIRST_TRACKER = "first"

        fun trackUsername(syncId: Int) = Preference.privateKey("pref_mangasync_username_$syncId")

        private fun trackPassword(syncId: Int) = Preference.privateKey("pref_mangasync_password_$syncId")

        private fun trackToken(syncId: Int) = Preference.privateKey("track_token_$syncId")
    }
}
