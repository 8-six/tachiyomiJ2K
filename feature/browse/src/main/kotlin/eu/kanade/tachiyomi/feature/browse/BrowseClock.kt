package eu.kanade.tachiyomi.feature.browse

/** The time a source is recorded as last used at, in epoch milliseconds; tests pin it. */
fun interface BrowseClock {
    fun now(): Long
}
