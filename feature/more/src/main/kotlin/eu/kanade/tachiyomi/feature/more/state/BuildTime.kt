package eu.kanade.tachiyomi.feature.more.state

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

// The stamp the build carries, as J2K writes it: minutes in UTC, for example 2026-12-18T10:30Z.
private val BUILD_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mmX", Locale.ROOT)

/**
 * J2K's About "Build time": the build's UTC [stamp] in the reader's [zone] and [locale]. Null hides the row (debug
 * builds carry none); a stamp that does not parse shows as it is, as J2K does.
 */
fun formatBuildTime(
    stamp: String,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String? =
    stamp.takeIf(String::isNotBlank)?.let { raw ->
        runCatching {
            DateTimeFormatter
                .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(locale)
                .format(ZonedDateTime.parse(raw, BUILD_STAMP).withZoneSameInstant(zone))
        }.getOrDefault(raw)
    }
