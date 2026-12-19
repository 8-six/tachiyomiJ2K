package eu.kanade.tachiyomi.core.novel.document

private const val CONTEXT_LENGTH = 24
private val INSEPARABLE_SPACES = Regex("""[\u00a0\u2007\u202f\t]""")

/**
 * Maps the historical plain text to/from this parser's normalization. Preserve matching UTF-16 positions and use
 * nearby context where a separator or whitespace run changed. Keep an approximate position if the context is
 * ambiguous.
 */
class NovelOffsetMap(
    private val legacy: String,
    private val current: String,
) {
    private val matchingStart by lazy {
        legacy.commonPrefixWith(current).length
    }

    private val matchingEnd by lazy {
        legacy.substring(matchingStart).commonSuffixWith(current.substring(matchingStart)).length
    }

    fun fromLegacy(offset: Int): Int = map(old = legacy, new = current, offset = offset)

    fun toLegacy(offset: Int): Int = map(old = current, new = legacy, offset = offset)

    private fun map(
        old: String,
        new: String,
        offset: Int,
    ): Int {
        val safe = old.safeOffset(offset)

        return when {
            old == new || safe == 0 || safe < matchingStart -> {
                new.safeOffset(safe)
            }

            safe >= old.length - matchingEnd -> {
                new.safeOffset(new.length - (old.length - safe))
            }

            else -> {
                val approximate = (safe.toLong() * new.length / old.length).toInt()

                new.reanchor(old.anchorAt(safe), approximate)
            }
        }
    }
}

internal fun String.safeOffset(offset: Int): Int {
    val bounded = offset.coerceIn(minimumValue = 0, maximumValue = length)

    return if (bounded in 1 until length && this[bounded].isLowSurrogate() &&
        this[bounded - 1].isHighSurrogate()
    ) {
        bounded - 1
    } else {
        bounded
    }
}

internal fun String.anchorAt(offset: Int) =
    AnchorContext(
        before = substring(startIndex = safeOffset(offset - CONTEXT_LENGTH), endIndex = offset),
        after = substring(startIndex = offset, endIndex = safeOffset(offset + CONTEXT_LENGTH)),
    )

internal fun String.reanchor(
    context: AnchorContext?,
    fallback: Int,
): Int = safeOffset(context?.let { comparableWhitespace().anchoredOffset(it) } ?: fallback)

internal fun String.uniqueIndexOf(needle: String): Int? {
    if (needle.isEmpty()) return null
    val first = indexOf(needle)

    return first.takeIf { it >= 0 && indexOf(needle, it + 1) < 0 }
}

private fun String.comparableWhitespace() = replace(INSEPARABLE_SPACES, " ")

private fun String.anchoredOffset(context: AnchorContext): Int? {
    val before = context.before.comparableWhitespace()
    val after = context.after.comparableWhitespace()

    return uniqueIndexOf(before + after)?.plus(before.length) ?: oneSidedOffset(before, after)
}

// One side of the context alone counts only when the other side is missing or agrees with it.
private fun String.oneSidedOffset(
    before: String,
    after: String,
): Int? {
    val left = uniqueIndexOf(before)?.plus(before.length)
    val right = uniqueIndexOf(after)

    return if (left == null || right == null || left == right) left ?: right else null
}
