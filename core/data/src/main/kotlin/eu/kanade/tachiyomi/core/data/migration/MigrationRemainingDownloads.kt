package eu.kanade.tachiyomi.core.data.migration

/** The downloaded chapters a moved work left under its old source, and the room they take. */
data class MigrationRemainingDownloads(
    val count: Int = 0,
    val bytes: Long = 0,
)
