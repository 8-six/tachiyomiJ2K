package eu.kanade.tachiyomi.core.track.shikimori

/** The Shikimori name of the tracker [status], as J2K's `toShikimoriStatus`. */
internal fun toShikimoriStatus(status: Int): String =
    when (status) {
        Shikimori.READING -> "watching"
        Shikimori.COMPLETED -> "completed"
        Shikimori.ON_HOLD -> "on_hold"
        Shikimori.DROPPED -> "dropped"
        Shikimori.PLAN_TO_READ -> "planned"
        Shikimori.REREADING -> "rewatching"
        else -> throw IllegalArgumentException("Shikimori has no status $status")
    }

/** The tracker status of the Shikimori [status], as J2K's `toTrackStatus`; null for one J2K doesn't know. */
internal fun toTrackStatus(status: String): Int? =
    when (status) {
        "watching" -> Shikimori.READING
        "completed" -> Shikimori.COMPLETED
        "on_hold" -> Shikimori.ON_HOLD
        "dropped" -> Shikimori.DROPPED
        "planned" -> Shikimori.PLAN_TO_READ
        "rewatching" -> Shikimori.REREADING
        else -> null
    }
