package eu.kanade.tachiyomi.source.local

/** Case-insensitive order that compares runs of digits by value: "page 2" before "page 10". */
internal val NaturalIgnoreCase: Comparator<String> = Comparator(::compareNaturalIgnoreCase)

internal fun compareNaturalIgnoreCase(
    first: String,
    second: String,
): Int {
    var i = 0
    var j = 0
    var result = 0

    while (result == 0 && i < first.length && j < second.length) {
        if (first[i].isAsciiDigit() && second[j].isAsciiDigit()) {
            val endFirst = first.digitRunEnd(i)
            val endSecond = second.digitRunEnd(j)

            result =
                compareDigitRuns(
                    first = first.substring(startIndex = i, endIndex = endFirst),
                    second = second.substring(startIndex = j, endIndex = endSecond),
                )
            i = endFirst
            j = endSecond
        } else {
            result = compareChars(first = first[i], second = second[j])
            i++
            j++
        }
    }

    return if (result != 0) result else (first.length - i).compareTo(second.length - j)
}

// A digit sorts before any other character, as in the comparator of the J2K local source.
private fun compareChars(
    first: Char,
    second: Char,
): Int =
    when {
        first.isAsciiDigit() -> -1
        second.isAsciiDigit() -> 1
        else -> first.lowercaseChar().compareTo(second.lowercaseChar())
    }

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

private fun String.digitRunEnd(start: Int): Int {
    var end = start

    while (end < length && this[end].isAsciiDigit()) {
        end++
    }

    return end
}

private fun compareDigitRuns(
    first: String,
    second: String,
): Int {
    val a = first.trimStart('0')
    val b = second.trimStart('0')

    return if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)
}
