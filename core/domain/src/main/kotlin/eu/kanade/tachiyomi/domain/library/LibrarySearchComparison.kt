package eu.kanade.tachiyomi.domain.library

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun matchesComparison(
    entry: LibraryEntry,
    field: LibrarySearchComparisonField,
    comparator: LibrarySearchComparator,
    value: String,
): Boolean =
    when (field) {
        LibrarySearchComparisonField.ID -> {
            compareLong(actual = entry.id, query = value, comparator = comparator)
        }

        LibrarySearchComparisonField.DATE_ADDED -> {
            compareDate(
                timestamp = entry.details.activity.dateAdded,
                value = value,
                comparator = comparator,
            )
        }

        LibrarySearchComparisonField.UNREAD -> {
            compareInt(actual = entry.unreadCount, query = value, comparator = comparator)
        }

        LibrarySearchComparisonField.READ -> {
            compareInt(actual = entry.readCount, query = value, comparator = comparator)
        }

        LibrarySearchComparisonField.TOTAL -> {
            compareInt(actual = entry.totalChapters, query = value, comparator = comparator)
        }

        LibrarySearchComparisonField.SCORE -> {
            compareScore(entry = entry, comparator = comparator, value = value)
        }
    }

private fun compareLong(
    actual: Long?,
    query: String,
    comparator: LibrarySearchComparator,
): Boolean {
    val target = query.toLongOrNull() ?: return false

    return actual != null && comparator.apply(first = actual, second = target)
}

private fun compareInt(
    actual: Int,
    query: String,
    comparator: LibrarySearchComparator,
): Boolean {
    val target = query.toIntOrNull() ?: return false

    return comparator.apply(first = actual, second = target)
}

private fun compareScore(
    entry: LibraryEntry,
    comparator: LibrarySearchComparator,
    value: String,
): Boolean {
    val target = value.toFloatOrNull() ?: return false
    val score = entry.details.activity.tracking.score

    return if (comparator == LibrarySearchComparator.EQ) {
        comparator.apply(first = score, second = target)
    } else {
        score > 0f && comparator.apply(first = score, second = target)
    }
}

private fun compareDate(
    timestamp: Long,
    value: String,
    comparator: LibrarySearchComparator,
): Boolean {
    val target = runCatching { LocalDate.parse(value) }.getOrNull() ?: return false
    val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

    return comparator.apply(first = date, second = target)
}
