package eu.kanade.tachiyomi.domain.library

internal class LibrarySearchLexer {
    fun tokenize(input: String): List<LibrarySearchToken> {
        val tokens = mutableListOf<LibrarySearchToken>()
        var index = 0

        while (index < input.length) {
            index = readToken(input = input, index = index, tokens = tokens)
        }

        return tokens
    }

    private fun readToken(
        input: String,
        index: Int,
        tokens: MutableList<LibrarySearchToken>,
    ): Int {
        val operatorEnd = readOperatorToken(input = input, index = index, tokens = tokens)

        if (operatorEnd >= 0) return operatorEnd

        val char = input[index]
        val nextIndex =
            when {
                char.isWhitespace() || char == ',' -> {
                    index + 1
                }

                char == '-' && isUnaryNot(input = input, index = index) -> {
                    tokens += LibrarySearchToken.Not
                    index + 1
                }

                char.isLetter() || char == '_' -> {
                    val identEnd = identifierEnd(input = input, start = index)

                    readIdentifierToken(input = input, start = index, identEnd = identEnd, tokens = tokens)
                }

                char == '"' || char == '\'' -> {
                    val quoted = readQuoted(input = input, quoteIndex = index)

                    tokens += LibrarySearchToken.General(quoted.value)
                    quoted.nextIndex
                }

                else -> {
                    val valueEnd = unquotedEnd(input = input, start = index)

                    tokens += LibrarySearchToken.General(input.substring(startIndex = index, endIndex = valueEnd))
                    valueEnd
                }
            }

        return nextIndex
    }

    private fun readOperatorToken(
        input: String,
        index: Int,
        tokens: MutableList<LibrarySearchToken>,
    ): Int {
        val char = input[index]
        val next = input.getOrNull(index + 1)
        val token =
            when {
                char == '(' -> LibrarySearchToken.LParen
                char == ')' -> LibrarySearchToken.RParen
                char == '&' && next == '&' -> LibrarySearchToken.And
                char == '|' && next == '|' -> LibrarySearchToken.Or
                else -> null
            } ?: return -1

        tokens += token

        return if (token == LibrarySearchToken.LParen || token == LibrarySearchToken.RParen) index + 1 else index + 2
    }

    private fun readIdentifierToken(
        input: String,
        start: Int,
        identEnd: Int,
        tokens: MutableList<LibrarySearchToken>,
    ): Int {
        val identifier = input.substring(startIndex = start, endIndex = identEnd)

        return if (input.getOrNull(identEnd) == ':') {
            val value = readValue(input = input, start = identEnd + 1)

            tokens += LibrarySearchToken.Field(field = identifier, value = value.value)
            value.nextIndex
        } else {
            readComparatorToken(input = input, start = start, identEnd = identEnd, tokens = tokens)
        }
    }

    private fun readComparatorToken(
        input: String,
        start: Int,
        identEnd: Int,
        tokens: MutableList<LibrarySearchToken>,
    ): Int {
        val identifier = input.substring(startIndex = start, endIndex = identEnd)
        val comparatorLength =
            when {
                input.startsWith(">=", startIndex = identEnd) -> 2

                input.startsWith("<=", startIndex = identEnd) -> 2

                input.getOrNull(identEnd) == '>' ||
                    input.getOrNull(identEnd) == '<' ||
                    input.getOrNull(identEnd) == '=' -> 1

                else -> 0
            }

        return if (comparatorLength > 0) {
            val symbols = input.substring(startIndex = identEnd, endIndex = identEnd + comparatorLength)
            val value = readValue(input = input, start = identEnd + comparatorLength)

            tokens += LibrarySearchToken.CompField(field = identifier, comparator = symbols, value = value.value)
            value.nextIndex
        } else {
            val end = unquotedEnd(input = input, start = start)

            tokens += LibrarySearchToken.General(input.substring(startIndex = start, endIndex = end))
            end
        }
    }

    private fun readValue(
        input: String,
        start: Int,
    ): ParsedValue =
        when {
            start >= input.length || input[start].isWhitespace() || input[start] == ',' -> {
                ParsedValue(value = "", nextIndex = start)
            }

            input[start] == '(' || input[start] == ')' -> {
                ParsedValue(value = "", nextIndex = start)
            }

            input[start] == '"' || input[start] == '\'' -> {
                readQuoted(input = input, quoteIndex = start)
            }

            else -> {
                val end = unquotedEnd(input = input, start = start)

                ParsedValue(value = input.substring(startIndex = start, endIndex = end), nextIndex = end)
            }
        }

    private fun readQuoted(
        input: String,
        quoteIndex: Int,
    ): ParsedValue {
        val quote = input[quoteIndex]
        var end = quoteIndex + 1

        while (end < input.length && input[end] != quote) {
            end++
        }

        val nextIndex = if (end < input.length) end + 1 else end

        return ParsedValue(value = input.substring(startIndex = quoteIndex + 1, endIndex = end), nextIndex = nextIndex)
    }

    private fun unquotedEnd(
        input: String,
        start: Int,
    ): Int {
        var end = start

        while (end < input.length && !isSeparator(input = input, index = end)) {
            end++
        }

        return end
    }

    private fun isSeparator(
        input: String,
        index: Int,
    ): Boolean {
        val char = input[index]
        val isPunctuation = char.isWhitespace() || char in ",()"
        val isOperator = (char == '&' || char == '|') && input.getOrNull(index + 1) == char

        return isPunctuation || isOperator
    }

    private fun identifierEnd(
        input: String,
        start: Int,
    ): Int {
        var end = start

        while (end < input.length && (input[end].isLetterOrDigit() || input[end] == '_')) {
            end++
        }

        return end
    }

    private fun isUnaryNot(
        input: String,
        index: Int,
    ): Boolean {
        val next = input.getOrNull(index + 1)

        return when {
            next == null -> true
            next.isWhitespace() -> false
            else -> next != ','
        }
    }

    private data class ParsedValue(
        val value: String,
        val nextIndex: Int,
    )
}
