package eu.kanade.tachiyomi.domain.migration

import java.text.Normalizer
import java.util.Locale

object MigrationTitleNormalizer {
    private val COMBINING_MARKS = Regex("\\p{M}+")
    private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")

    fun normalizeTitle(title: String): String {
        val apostrophes = title.replace(oldValue = "’", newValue = "'")
        val decomposed = Normalizer.normalize(apostrophes, Normalizer.Form.NFD)
        val withoutMarks = COMBINING_MARKS.replace(input = decomposed, replacement = "")
        val lowered = withoutMarks.lowercase(Locale.ROOT)
        val separated = NON_WORD.replace(input = lowered, replacement = " ")

        return separated.trim()
    }

    fun normalizeAuthorTokens(author: String?): Set<String> {
        if (author.isNullOrBlank()) return emptySet()

        val separated =
            author
                .replace(oldValue = ",", newValue = " ")
                .replace(oldValue = "/", newValue = " ")
                .replace(oldValue = "&", newValue = " ")
                .replace(oldValue = ";", newValue = " ")
                .replace(oldValue = " x ", newValue = " ")
                .replace(oldValue = " - ", newValue = " ")
        val normalized = normalizeTitle(separated)

        return if (normalized.isEmpty()) emptySet() else normalized.split(" ").filter { it.isNotEmpty() }.toSet()
    }

    fun similarity(
        left: String,
        right: String,
    ): Double =
        when {
            left == right -> {
                1.0
            }

            left.isEmpty() || right.isEmpty() -> {
                0.0
            }

            else -> {
                1.0 - levenshtein(left, right).toDouble() /
                    maxOf(a = left.length, b = right.length)
            }
        }

    private fun levenshtein(
        left: String,
        right: String,
    ): Int {
        var previous = IntArray(right.length + 1) { index -> index }

        for (leftIndex in left.indices) {
            val current = IntArray(right.length + 1)

            current[0] = leftIndex + 1

            for (rightIndex in right.indices) {
                val substitution = previous[rightIndex] + if (left[leftIndex] == right[rightIndex]) 0 else 1
                val insertion = current[rightIndex] + 1
                val deletion = previous[rightIndex + 1] + 1

                current[rightIndex + 1] = minOf(a = substitution, b = insertion, c = deletion)
            }

            previous = current
        }

        return previous[right.length]
    }
}
