package eu.kanade.tachiyomi.core.novel.text

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class NovelTableColumnsTest {
    @Test
    fun preferredWidthsFitLeftoverIsNotDistributed() {
        val widths =
            NovelTableColumns.widths(
                minimum = intArrayOf(10, 20),
                preferred = intArrayOf(30, 40),
                available = 100,
                spacing = 10,
            )

        assertArrayEquals(intArrayOf(30, 40), widths)
    }

    @Test
    fun preferredBelowMinimumIsRaisedToMinimum() {
        val widths =
            NovelTableColumns.widths(
                minimum = intArrayOf(30, 10),
                preferred = intArrayOf(20, 20),
                available = 100,
                spacing = 10,
            )

        assertArrayEquals(intArrayOf(30, 20), widths)
    }

    @Test
    fun extraAboveMinimaIsSharedProportionallyToPreferredMinusMinimum() {
        val widths =
            NovelTableColumns.widths(
                minimum = intArrayOf(10, 10, 10),
                preferred = intArrayOf(30, 20, 10),
                available = 54,
                spacing = 6,
            )

        assertArrayEquals(intArrayOf(14, 12, 10), widths)
    }

    @Test
    fun exactSumRoundingGivesRemaindersToLargestFractionsTiesByLowerIndex() {
        val tied =
            NovelTableColumns.widths(
                minimum = intArrayOf(0, 0, 0),
                preferred = intArrayOf(10, 10, 10),
                available = 20,
                spacing = 0,
            )

        assertArrayEquals(intArrayOf(7, 7, 6), tied)

        val largestFraction =
            NovelTableColumns.widths(
                minimum = intArrayOf(10, 0, 0),
                preferred = intArrayOf(20, 30, 10),
                available = 34,
                spacing = 0,
            )

        assertArrayEquals(intArrayOf(15, 14, 5), largestFraction)
    }

    @Test
    fun minimaThatDoNotFitAreScaledDownProportionallyToExactSum() {
        val widths =
            NovelTableColumns.widths(
                minimum = intArrayOf(10, 20, 30),
                preferred = intArrayOf(15, 25, 35),
                available = 31,
                spacing = 0,
            )

        assertArrayEquals(intArrayOf(5, 10, 16), widths)
    }

    @Test
    fun scaledDownColumnsKeepAtLeastOnePixelEach() {
        val widths =
            NovelTableColumns.widths(
                minimum = intArrayOf(100, 1, 1),
                preferred = intArrayOf(100, 1, 1),
                available = 51,
                spacing = 0,
            )

        assertArrayEquals(intArrayOf(49, 1, 1), widths)
    }

    @Test
    fun budgetIsClampedToAtLeastOnePixelPerColumn() {
        val widths =
            NovelTableColumns.widths(
                minimum = intArrayOf(10, 10),
                preferred = intArrayOf(20, 20),
                available = 1,
                spacing = 10,
            )

        assertArrayEquals(intArrayOf(1, 1), widths)
    }

    @Test
    fun mismatchedArraySizesThrow() {
        assertThrows(IllegalArgumentException::class.java) {
            NovelTableColumns.widths(
                minimum = intArrayOf(1, 2),
                preferred = intArrayOf(1),
                available = 100,
                spacing = 0,
            )
        }
    }

    @Test
    fun emptyArraysReturnEmptyResults() {
        assertArrayEquals(
            intArrayOf(),
            NovelTableColumns.widths(
                minimum = intArrayOf(),
                preferred = intArrayOf(),
                available = 100,
                spacing = 10,
            ),
        )
        assertArrayEquals(
            intArrayOf(),
            NovelTableColumns.cellStarts(intArrayOf(), spacing = 10),
        )
    }

    @Test
    fun cellStartsOffsetContentByHalfTheSpacing() {
        assertArrayEquals(
            intArrayOf(3, 19, 45),
            NovelTableColumns.cellStarts(intArrayOf(10, 20, 30), spacing = 6),
        )
        assertArrayEquals(
            intArrayOf(2, 17),
            NovelTableColumns.cellStarts(intArrayOf(10, 10), spacing = 5),
        )
    }
}
