package eu.kanade.tachiyomi.feature.tracking.state

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** J2K's reading dates: the date picker works in UTC days, the tracks keep local midnights. */
object ReadingDates {
    /** The local midnight of the day that the picker's [utcMillis] names. */
    fun fromPicker(
        utcMillis: Long,
        zone: ZoneId,
    ): Long =
        Instant
            .ofEpochMilli(utcMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

    /** The picker's selection for the local day of [millis]. */
    fun toPicker(
        millis: Long,
        zone: ZoneId,
    ): Long =
        Instant
            .ofEpochMilli(millis)
            .atZone(zone)
            .toLocalDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

    /**
     * The suggestion J2K offers next to a [current] date: the history's [suggested] date, when there is one and,
     * for a date already set, only when it is an earlier day than the one set.
     */
    fun suggestion(
        current: Long,
        suggested: Long,
        zone: ZoneId,
    ): Long? =
        when {
            suggested <= 0L -> null
            current <= 0L -> suggested
            current > suggested && day(current, zone) != day(suggested, zone) -> suggested
            else -> null
        }

    private fun day(
        millis: Long,
        zone: ZoneId,
    ): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
}
