package eu.kanade.tachiyomi.domain.migration

data class MigrationChapterNumber(
    val whole: Int,
    val fraction: Int = 0,
) : Comparable<MigrationChapterNumber> {
    init {
        require(whole >= 0) { "whole must be >= 0, was $whole" }
        require(fraction in 0..<FRACTION_RESOLUTION) {
            "fraction must be in 0..<$FRACTION_RESOLUTION, was $fraction"
        }
    }

    override fun compareTo(other: MigrationChapterNumber): Int {
        val wholeComparison = whole.compareTo(other.whole)

        return if (wholeComparison != 0) wholeComparison else fraction.compareTo(other.fraction)
    }

    companion object {
        const val FRACTION_RESOLUTION = 1_000
    }
}
