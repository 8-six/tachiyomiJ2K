package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.hikka.dto.HKManga
import eu.kanade.tachiyomi.core.track.hikka.dto.HKRead
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

private const val STATUS_READING = "reading"
private const val STATUS_COMPLETED = "completed"
private const val STATUS_ON_HOLD = "on_hold"
private const val STATUS_DROPPED = "dropped"
private const val STATUS_PLANNED = "planned"

private const val MILLIS_PER_SECOND = 1000L

// A tracking URL is https://hikka.io/manga/<slug>: J2K takes the fifth part split on slashes.
private const val SLUG_INDEX = 4

/** Hikka has no rereading status: a reread is sent as reading, with the reread count raised. */
internal fun Track.toApiStatus(): String =
    when (status) {
        Hikka.READING -> STATUS_READING
        Hikka.COMPLETED -> STATUS_COMPLETED
        Hikka.ON_HOLD -> STATUS_ON_HOLD
        Hikka.DROPPED -> STATUS_DROPPED
        Hikka.PLAN_TO_READ -> STATUS_PLANNED
        Hikka.REREADING -> STATUS_READING
        else -> throw IllegalArgumentException("Hikka has no status $status")
    }

/** The status id of a Hikka status; an unknown one is [TrackerException.InvalidResponse]. */
internal fun toTrackStatus(status: String): Int =
    when (status) {
        STATUS_READING -> Hikka.READING
        STATUS_COMPLETED -> Hikka.COMPLETED
        STATUS_ON_HOLD -> Hikka.ON_HOLD
        STATUS_DROPPED -> Hikka.DROPPED
        STATUS_PLANNED -> Hikka.PLAN_TO_READ
        else -> throw TrackerException.InvalidResponse(TrackerIds.HIKKA)
    }

/** Hikka identifies manga by slug; J2K derives the numeric media id from it with a name-based UUID. */
internal fun stringToNumber(input: String): Long {
    val uuid = UUID.nameUUIDFromBytes(input.toByteArray())

    return uuid.mostSignificantBits and Long.MAX_VALUE
}

/** The manga slug of [Track.trackingUrl]; a track without one can't be found on Hikka. */
internal fun Track.slug(): String =
    trackingUrl.split("/").getOrNull(SLUG_INDEX)?.takeIf { it.isNotEmpty() }
        ?: throw TrackerException.NotFound(TrackerIds.HIKKA)

internal fun secondsToMillis(seconds: Long?): Long = (seconds ?: 0L) * MILLIS_PER_SECOND

/** Epoch milliseconds as the epoch seconds Hikka takes, or null for no date. */
internal fun millisToSeconds(millis: Long): Long? = if (millis > 0L) millis / MILLIS_PER_SECOND else null

/** This track with the user's progress, score, status and dates from [read]. */
internal fun Track.withRead(read: HKRead): Track =
    copy(
        status = toTrackStatus(read.status),
        lastChapterRead = read.chapters.toFloat(),
        score = read.score.toFloat(),
        startedReadingDate = secondsToMillis(read.startDate),
        finishedReadingDate = secondsToMillis(read.endDate),
    )

/**
 * The search result of this manga. Without the user's entry the score is Hikka's own score of the
 * manga, as in J2K. The start date is the day in the device's time zone, as J2K formats it.
 */
internal fun HKManga.toTrackSearch(siteUrl: String): TrackSearch {
    val base =
        Track(
            syncId = TrackerIds.HIKKA,
            mediaId = stringToNumber(slug),
            title = titleUa ?: titleEn ?: titleOriginal,
            totalChapters = chapters ?: 0,
            score = score.toFloat(),
            trackingUrl = "$siteUrl/manga/$slug",
        )
    val userProgress = read?.firstOrNull()

    return TrackSearch(
        track = userProgress?.let(base::withRead) ?: base,
        coverUrl = image,
        publishingStatus = status,
        publishingType = mediaType?.replace(oldValue = "_", newValue = " ").orEmpty(),
        startDate = startDate?.takeIf { it != 0L }?.let(::localDay).orEmpty(),
    )
}

private fun localDay(epochSeconds: Long): String =
    Instant
        .ofEpochSecond(epochSeconds)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ISO_LOCAL_DATE)
