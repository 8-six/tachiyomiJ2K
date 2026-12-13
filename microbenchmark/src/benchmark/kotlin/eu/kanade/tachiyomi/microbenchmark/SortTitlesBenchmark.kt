package eu.kanade.tachiyomi.microbenchmark

import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.Setup
import kotlinx.benchmark.State

/**
 * Sample benchmark: sorts 1,000 titles the way a library list does. Copy this shape for real
 * pure Kotlin logic (parsers, sorters, reducers) once it exists in a JVM module.
 */
@State(Scope.Benchmark)
class SortTitlesBenchmark {
    private lateinit var titles: List<String>

    @Setup
    fun setUp() {
        titles = List(TITLE_COUNT) { index -> "Title ${(index * PRIME) % TITLE_COUNT}" }
    }

    @Benchmark
    fun sortCaseInsensitive(): List<String> = titles.sortedWith(String.CASE_INSENSITIVE_ORDER)

    private companion object {
        const val TITLE_COUNT = 1_000
        const val PRIME = 7_919
    }
}
