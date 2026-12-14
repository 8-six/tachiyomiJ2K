package eu.kanade.tachiyomi.source.local

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

private val OFFSET_WITHOUT_COLON: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ")

/** Epoch milliseconds of an OPF date, or null. A date without a zone counts as UTC. */
internal fun parseEpubDate(text: String): Long? {
    val value = text.trim()

    return millisOf { OffsetDateTime.parse(value).toInstant() }
        ?: millisOf { OffsetDateTime.parse(value, OFFSET_WITHOUT_COLON).toInstant() }
        ?: millisOf { LocalDateTime.parse(value).toInstant(ZoneOffset.UTC) }
        ?: millisOf { LocalDate.parse(value).atStartOfDay().toInstant(ZoneOffset.UTC) }
}

private fun millisOf(parse: () -> Instant): Long? =
    try {
        parse().toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    } catch (_: ArithmeticException) {
        // A parsable year such as +999999999 does not fit in epoch milliseconds.
        null
    }
