package eu.kanade.tachiyomi.core.track.kitsu

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The reading dates of Kitsu library entries. As in J2K the timestamp is written and read in the
 * device's time zone with a literal `Z`; java.time replaces J2K's shared SimpleDateFormat, which
 * isn't thread-safe.
 */
internal object KitsuDateHelper {
    private val formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH)

    /** [dateValue] in epoch milliseconds as Kitsu's date, or null when there is no date. */
    fun convert(
        dateValue: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String? {
        if (dateValue <= 0L) return null

        return formatter.format(Instant.ofEpochMilli(dateValue).atZone(zone))
    }

    /** Kitsu's date in epoch milliseconds, 0 when there is none. Throws [java.time.DateTimeException] if malformed. */
    fun parse(
        dateString: String?,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        if (dateString == null) return 0L

        return LocalDateTime
            .parse(dateString, formatter)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }
}
