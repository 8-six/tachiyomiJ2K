package eu.kanade.tachiyomi.core.novel.document

/**
 * Compare saved excerpts after folding inseparable spaces. A run that used to collapse to one space keeps
 * both of its original bounds so the painted range still covers the full run.
 */
internal class TextProjection(
    raw: String,
) {
    private val boundaries = IntArray(raw.length + 1)
    val text: String =
        buildString(raw.length) {
            raw.forEachIndexed { index, character ->
                val value =
                    when (character) {
                        '\u00a0', '\u2007', '\u202f', '\t' -> ' '
                        else -> character
                    }

                if (value != ' ' || lastOrNull() != ' ') {
                    boundaries[length] = index
                    append(value)
                }
            }

            boundaries[length] = raw.length
        }

    fun boundary(index: Int): Int = boundaries[index]

    fun indexOfBoundary(offset: Int): Int = boundaries.binarySearch(offset, toIndex = text.length + 1)
}
