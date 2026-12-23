package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibrarySearchComparator
import java.time.LocalDate

/** One term of J2K's search builder, ready to join the text of the search. */
data class LibrarySearchInsert(
    val term: String,
    /** The user types the value next: the cursor goes between the quotes, and one backspace drops the term. */
    val isValuePending: Boolean = false,
    val isExcluded: Boolean = false,
    /** Joins with "or", so works that match either side show. */
    val isOptional: Boolean = false,
) {
    companion object {
        fun text(option: LibrarySearchOption): LibrarySearchInsert =
            LibrarySearchInsert(term = "${option.token}:\"\"", isValuePending = true)

        fun value(
            option: LibrarySearchOption,
            value: String,
        ): LibrarySearchInsert = LibrarySearchInsert(term = "${option.token}:$value")

        fun number(
            option: LibrarySearchOption,
            comparator: LibrarySearchComparator,
        ): LibrarySearchInsert =
            LibrarySearchInsert(term = "${option.token}${comparator.symbol}", isValuePending = true)

        fun date(
            option: LibrarySearchOption,
            comparator: LibrarySearchComparator,
            day: LocalDate,
        ): LibrarySearchInsert = LibrarySearchInsert(term = "${option.token}${comparator.symbol}$day")

        /** Both days included; the parentheses keep the pair together next to an "or" or an exclusion. */
        fun dateRange(
            option: LibrarySearchOption,
            start: LocalDate,
            end: LocalDate,
        ): LibrarySearchInsert = LibrarySearchInsert(term = "(${option.token}>=$start, ${option.token}<=$end)")
    }
}

/** Adds the term to [query]; a separator or minus left at the end of the text gives way to the new one. */
fun LibrarySearchInsert.addedTo(query: String): LibrarySearchEdit {
    val existing =
        query
            .trimEnd()
            .removeSuffix(",")
            .removeSuffix("||")
            .removeSuffix("-")
            .trimEnd()
    val join =
        when {
            existing.isEmpty() -> ""
            isOptional -> " || "
            isExcluded -> " "
            else -> ", "
        }

    val text = existing + join + (if (isExcluded) "-" else "") + term

    return LibrarySearchEdit(
        text = text,
        cursor = if (text.endsWith("\"\"")) text.length - 1 else text.length,
        pendingStart = existing.length.takeIf { isValuePending },
    )
}
