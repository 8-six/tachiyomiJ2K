package eu.kanade.tachiyomi.domain.library

enum class LibrarySearchComparator(
    val symbol: String,
) {
    GTE(">="),
    LTE("<="),
    GT(">"),
    LT("<"),
    EQ("="),
    ;

    fun <T : Comparable<T>> apply(
        first: T,
        second: T,
    ): Boolean =
        when (this) {
            GTE -> first >= second
            LTE -> first <= second
            GT -> first > second
            LT -> first < second
            EQ -> first == second
        }

    companion object {
        private val lookup: Map<String, LibrarySearchComparator> = entries.associateBy { it.symbol }

        fun fromSymbol(symbol: String): LibrarySearchComparator? = lookup[symbol]
    }
}
