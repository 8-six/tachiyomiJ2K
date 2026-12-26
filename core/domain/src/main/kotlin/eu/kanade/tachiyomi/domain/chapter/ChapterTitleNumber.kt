package eu.kanade.tachiyomi.domain.chapter

/** True when [number] stands in this title as a whole number, so "Route 10" does not name chapter 1. */
fun String.namesNumber(number: String): Boolean {
    var from = indexOf(number)

    while (from >= 0) {
        val before = getOrNull(from - 1)
        val after = getOrNull(from + number.length)

        if (before?.isDigit() != true && after?.isDigit() != true) return true

        from = indexOf(number, from + 1)
    }

    return false
}
