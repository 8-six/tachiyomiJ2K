package eu.kanade.tachiyomi.domain.library

object NaturalOrderComparator : Comparator<String> {
    override fun compare(
        first: String,
        second: String,
    ): Int =
        compareNormalized(
            first = LibraryText.normalize(first),
            second = LibraryText.normalize(second),
        )

    private fun compareNormalized(
        first: String,
        second: String,
    ): Int {
        var firstIndex = 0
        var secondIndex = 0
        var result = 0

        while (result == 0 && firstIndex < first.length && secondIndex < second.length) {
            val firstChar = first[firstIndex]
            val secondChar = second[secondIndex]

            if (firstChar.isAsciiDigit() && secondChar.isAsciiDigit()) {
                val firstEnd = first.digitRunEnd(firstIndex)
                val secondEnd = second.digitRunEnd(secondIndex)

                result =
                    compareDigitRuns(
                        first = first.substring(startIndex = firstIndex, endIndex = firstEnd),
                        second = second.substring(startIndex = secondIndex, endIndex = secondEnd),
                    )
                firstIndex = firstEnd
                secondIndex = secondEnd
            } else {
                result = compareChars(first = firstChar, second = secondChar)
                firstIndex++
                secondIndex++
            }
        }

        return if (result != 0) result else (first.length - firstIndex).compareTo(second.length - secondIndex)
    }

    private fun compareChars(
        first: Char,
        second: Char,
    ): Int =
        when {
            first.isAsciiDigit() -> -1
            second.isAsciiDigit() -> 1
            else -> first.compareTo(second)
        }

    private fun compareDigitRuns(
        first: String,
        second: String,
    ): Int {
        val trimmedFirst = first.trimStart('0')
        val trimmedSecond = second.trimStart('0')

        return if (trimmedFirst.length != trimmedSecond.length) {
            trimmedFirst.length.compareTo(trimmedSecond.length)
        } else {
            trimmedFirst.compareTo(trimmedSecond)
        }
    }

    private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

    private fun String.digitRunEnd(start: Int): Int {
        var end = start

        while (end < length && this[end].isAsciiDigit()) {
            end++
        }

        return end
    }
}
