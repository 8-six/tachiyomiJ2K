package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.Track
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

private const val STATUS_READING = "reading"
private const val STATUS_COMPLETED = "completed"
private const val STATUS_ON_HOLD = "on_hold"
private const val STATUS_DROPPED = "dropped"
private const val STATUS_PLAN_TO_READ = "plan_to_read"

/** The status MyAnimeList takes; a reread is sent as reading with `is_rereading`. */
internal fun Track.toMyAnimeListStatus(): String? =
    when (status) {
        MyAnimeList.READING -> STATUS_READING
        MyAnimeList.COMPLETED -> STATUS_COMPLETED
        MyAnimeList.ON_HOLD -> STATUS_ON_HOLD
        MyAnimeList.DROPPED -> STATUS_DROPPED
        MyAnimeList.PLAN_TO_READ -> STATUS_PLAN_TO_READ
        MyAnimeList.REREADING -> STATUS_READING
        else -> null
    }

/** The status id of a MyAnimeList status; an unknown one counts as reading, as in J2K. */
internal fun statusFromMyAnimeList(status: String): Int =
    when (status) {
        STATUS_READING -> MyAnimeList.READING
        STATUS_COMPLETED -> MyAnimeList.COMPLETED
        STATUS_ON_HOLD -> MyAnimeList.ON_HOLD
        STATUS_DROPPED -> MyAnimeList.DROPPED
        STATUS_PLAN_TO_READ -> MyAnimeList.PLAN_TO_READ
        else -> MyAnimeList.READING
    }

/**
 * This track with the user's [listStatus] from MyAnimeList. A reading date MyAnimeList lacks keeps
 * the track's own, as J2K does.
 */
internal fun Track.withListStatus(listStatus: MyAnimeListListStatus): Track {
    val startedDate = parseMyAnimeListDate(listStatus.startDate)
    val finishedDate = parseMyAnimeListDate(listStatus.finishDate)

    return copy(
        status = if (listStatus.isRereading) MyAnimeList.REREADING else statusFromMyAnimeList(listStatus.status),
        lastChapterRead = listStatus.numChaptersRead,
        score = listStatus.score.toFloat(),
        startedReadingDate = if (startedReadingDate <= 0L || startedDate > 0L) startedDate else startedReadingDate,
        finishedReadingDate =
            if (finishedReadingDate <= 0L || finishedDate > 0L) finishedDate else finishedReadingDate,
    )
}

/**
 * The start of the day [isoDate] (`yyyy-MM-dd`) in the device's time zone, as J2K reads it, or 0 when
 * MyAnimeList sent none or only a month or a year.
 */
internal fun parseMyAnimeListDate(isoDate: String): Long =
    try {
        LocalDate
            .parse(isoDate)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    } catch (_: DateTimeParseException) {
        0L
    }

/** The day of [epochTime] in the device's time zone, or an empty date, which clears it on MyAnimeList. */
internal fun toMyAnimeListDate(epochTime: Long): String =
    if (epochTime <= 0L) {
        ""
    } else {
        Instant
            .ofEpochMilli(epochTime)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
