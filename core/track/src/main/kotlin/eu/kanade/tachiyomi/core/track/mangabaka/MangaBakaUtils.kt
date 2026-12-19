package eu.kanade.tachiyomi.core.track.mangabaka

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

private val STATUS_NAMES =
    mapOf(
        MangaBaka.CONSIDERING to "considering",
        MangaBaka.COMPLETED to "completed",
        MangaBaka.DROPPED to "dropped",
        MangaBaka.PAUSED to "paused",
        MangaBaka.PLAN_TO_READ to "plan_to_read",
        MangaBaka.READING to "reading",
        MangaBaka.REREADING to "rereading",
    )

private val STATUS_IDS = STATUS_NAMES.entries.associate { (id, name) -> name to id }

// MangaBaka sends dates as midnight UTC; J2K reads the fields as local time, so the day stays the day.
private val DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")

/** The status name MangaBaka takes for the status id [status]. J2K fails on a status it doesn't know too. */
internal fun toApiStatus(status: Int): String =
    STATUS_NAMES[status] ?: throw IllegalArgumentException("MangaBaka has no status $status")

/** The status id of the MangaBaka status name [state], or null for a name J2K doesn't know. */
internal fun statusFromApi(state: String): Int? = STATUS_IDS[state]

/** The day of [epochMillis] in [zone], as MangaBaka takes dates (`yyyy-MM-dd`). */
internal fun formatMangaBakaDate(
    epochMillis: Long,
    zone: ZoneId,
): String =
    Instant
        .ofEpochMilli(epochMillis)
        .atZone(zone)
        .format(DateTimeFormatter.ISO_LOCAL_DATE)

/**
 * The time of [date] in [zone], as J2K reads it: `yyyy-MM-ddTHH:mm:ssZ` with its fields taken as local
 * time, else the start of its `yyyy-MM-dd` day; 0 when there is none or it can't be read.
 */
internal fun parseMangaBakaDate(
    date: String?,
    zone: ZoneId,
): Long {
    val dateTime = date?.takeIf { it.isNotEmpty() }?.let(::readDateTime) ?: return 0L

    return dateTime.atZone(zone).toInstant().toEpochMilli()
}

private fun readDateTime(date: String): LocalDateTime? =
    try {
        LocalDateTime.parse(date, DATE_TIME_FORMAT)
    } catch (_: DateTimeParseException) {
        readDayStart(date)
    }

private fun readDayStart(date: String): LocalDateTime? =
    try {
        LocalDate.parse(date.substringBefore('T')).atStartOfDay()
    } catch (_: DateTimeParseException) {
        null
    }
