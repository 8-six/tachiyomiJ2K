package eu.kanade.tachiyomi.core.track

/** The J2K preference keys of the trackers, so credentials and settings carry over in backups. */
object TrackPreferenceKeys {
    // J2K marks private keys with this prefix, which backups leave out.
    private const val PRIVATE_PREFIX = "__PRIVATE_"

    const val ANILIST_SCORE_TYPE = "anilist_score_type"

    // J2K's tracker details, the details synced from trackers to a work.
    const val METADATA_AUTO_SYNC = "tracker_auto_sync_metadata"
    const val METADATA_AUTO_SYNC_ON_REFRESH = "tracker_auto_sync_metadata_on_refresh"
    const val METADATA_SYNC_FIELDS = "tracker_metadata_sync_fields"
    const val METADATA_ANONYMOUS_TRACKERS = "tracker_metadata_anonymous_trackers"
    const val METADATA_FILL_GAPS = "tracker_metadata_fill_gaps"
    const val METADATA_OVERWRITE_EDITS = "tracker_metadata_overwrite_edits"
    const val METADATA_COVER_SELECTION = "tracker_metadata_cover_selection"
    const val METADATA_TAGS_MODE = "tracker_metadata_tags_mode"
    const val METADATA_SERIES_TYPE_TAG = "tracker_metadata_series_type_tag"
    const val METADATA_ALTERNATIVE_TITLES = "tracker_metadata_alternative_titles"
    const val COMICK_LATEST_COVER = "comick_latest_cover"
    const val HIDE_SPOILER_TAGS = "tracker_hide_spoiler_tags"
    const val ANILIST_MIN_TAG_RANK = "anilist_min_tag_rank"

    /** The cover with the most pixels of all the trackers that have one. */
    const val COVER_BEST_QUALITY = "quality"

    /** The cover of the first tracker that has one, in the order the trackers are asked in. */
    const val COVER_FIRST_TRACKER = "first"

    fun username(syncId: Int): String = "${PRIVATE_PREFIX}pref_mangasync_username_$syncId"

    fun password(syncId: Int): String = "${PRIVATE_PREFIX}pref_mangasync_password_$syncId"

    fun token(syncId: Int): String = "${PRIVATE_PREFIX}track_token_$syncId"
}
