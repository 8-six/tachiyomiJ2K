package eu.kanade.tachiyomi.domain.library

internal class LibrarySearchParser {
    fun parse(query: String): LibrarySearch {
        val terms = mutableListOf<LibrarySearchTerm>()
        var index = 0

        while (index < query.length) {
            index = skipSeparators(query, index)

            if (index >= query.length) {
                break
            }

            val isNegated = query[index] == '-'
            val termStart = if (isNegated) index + 1 else index
            val term = readTerm(query, termStart)

            index = term.nextIndex

            if (term.value.isNotEmpty() || term.field != null) {
                terms.add(
                    LibrarySearchTerm(
                        field = term.field,
                        value = term.value,
                        isNegated = isNegated,
                    ),
                )
            }
        }

        return LibrarySearch(terms)
    }

    private fun readTerm(
        input: String,
        start: Int,
    ): ParsedTerm =
        when {
            start >= input.length || isSeparator(input[start]) -> {
                ParsedTerm(
                    field = null,
                    value = "",
                    nextIndex = start,
                )
            }

            isQuote(input[start]) -> {
                readQuoted(input, start, field = null)
            }

            else -> {
                readUnquoted(input, start)
            }
        }

    private fun readUnquoted(
        input: String,
        start: Int,
    ): ParsedTerm {
        val end = unquotedEnd(input, start)
        val colon = input.indexOf(':', start)
        val field =
            if (colon in start until end) {
                LibrarySearchField.fromAlias(input.substring(startIndex = start, endIndex = colon))
            } else {
                null
            }

        return if (field == null) {
            ParsedTerm(field = null, value = input.substring(startIndex = start, endIndex = end), nextIndex = end)
        } else {
            val valueStart = colon + 1

            if (valueStart < input.length && isQuote(input[valueStart])) {
                readQuoted(input, valueStart, field)
            } else {
                val valueEnd = unquotedEnd(input, valueStart)

                ParsedTerm(
                    field = field,
                    value = input.substring(startIndex = valueStart, endIndex = valueEnd),
                    nextIndex = valueEnd,
                )
            }
        }
    }

    private fun readQuoted(
        input: String,
        quoteIndex: Int,
        field: LibrarySearchField?,
    ): ParsedTerm {
        val quote = input[quoteIndex]
        var end = quoteIndex + 1

        while (end < input.length && input[end] != quote) {
            end++
        }

        val nextIndex = if (end < input.length) end + 1 else end

        return ParsedTerm(
            field = field,
            value = input.substring(startIndex = quoteIndex + 1, endIndex = end),
            nextIndex = nextIndex,
        )
    }

    private fun skipSeparators(
        input: String,
        start: Int,
    ): Int {
        var index = start

        while (index < input.length && isSeparator(input[index])) {
            index++
        }

        return index
    }

    private fun unquotedEnd(
        input: String,
        start: Int,
    ): Int {
        var end = start

        while (end < input.length && !isSeparator(input[end])) {
            end++
        }

        return end
    }

    private fun isSeparator(char: Char): Boolean = char.isWhitespace() || char == ','

    private fun isQuote(char: Char): Boolean = char == '"' || char == '\''

    private data class ParsedTerm(
        val field: LibrarySearchField?,
        val value: String,
        val nextIndex: Int,
    )
}
