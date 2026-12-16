package eu.kanade.tachiyomi.core.track

/** The J2K preference keys of the trackers, so credentials and settings carry over in backups. */
object TrackPreferenceKeys {
    // J2K marks private keys with this prefix, which backups leave out.
    private const val PRIVATE_PREFIX = "__PRIVATE_"

    const val ANILIST_SCORE_TYPE = "anilist_score_type"

    fun username(syncId: Int): String = "${PRIVATE_PREFIX}pref_mangasync_username_$syncId"

    fun password(syncId: Int): String = "${PRIVATE_PREFIX}pref_mangasync_password_$syncId"

    fun token(syncId: Int): String = "${PRIVATE_PREFIX}track_token_$syncId"
}
