package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.Track

/** Kitsu rates out of twenty, the app scores out of ten. */
internal const val KITSU_RATING_PER_POINT = 2

/** The track's status as Kitsu names it. */
internal fun Track.toKitsuStatus(): String =
    when (status) {
        Kitsu.READING -> "current"
        Kitsu.COMPLETED -> "completed"
        Kitsu.ON_HOLD -> "on_hold"
        Kitsu.DROPPED -> "dropped"
        Kitsu.PLAN_TO_READ -> "planned"
        else -> throw IllegalArgumentException("Unknown Kitsu status $status")
    }

/** The track's score as Kitsu's `ratingTwenty`, sent as text as J2K does, or null when unscored. */
internal fun Track.toKitsuScore(): String? =
    if (score > 0) (score * KITSU_RATING_PER_POINT).toInt().toString() else null

/** The status of Kitsu's status [name], or null when Kitsu sent one J2K doesn't know. */
internal fun kitsuStatus(name: String): Int? =
    when (name) {
        "current" -> Kitsu.READING
        "completed" -> Kitsu.COMPLETED
        "on_hold" -> Kitsu.ON_HOLD
        "dropped" -> Kitsu.DROPPED
        "planned" -> Kitsu.PLAN_TO_READ
        else -> null
    }
