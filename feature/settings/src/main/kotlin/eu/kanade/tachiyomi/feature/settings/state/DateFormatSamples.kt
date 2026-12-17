package eu.kanade.tachiyomi.feature.settings.state

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** J2K's `app_date_format` choices; the empty pattern is the short system format. */
val DATE_FORMAT_PATTERNS: List<String> = listOf("", "MM/dd/yy", "dd/MM/yy", "yyyy-MM-dd", "dd MMM yyyy", "MMM dd, yyyy")

fun formatDateSample(
    pattern: String,
    millis: Long,
    locale: Locale,
): String {
    val format =
        if (pattern.isEmpty()) {
            DateFormat.getDateInstance(DateFormat.SHORT, locale)
        } else {
            SimpleDateFormat(pattern, locale)
        }

    return format.format(Date(millis))
}
