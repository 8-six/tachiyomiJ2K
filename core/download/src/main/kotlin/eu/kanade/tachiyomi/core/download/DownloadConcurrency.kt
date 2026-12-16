package eu.kanade.tachiyomi.core.download

data class DownloadConcurrency(
    val maxConcurrentSources: Int = DEFAULT_MAX_CONCURRENT_SOURCES,
    val maxConcurrentPages: Int = DEFAULT_MAX_CONCURRENT_PAGES,
) {
    init {
        require(maxConcurrentSources in SOURCE_LIMIT) {
            "maxConcurrentSources must be in $SOURCE_LIMIT, was $maxConcurrentSources"
        }

        require(maxConcurrentPages in PAGE_LIMIT) {
            "maxConcurrentPages must be in $PAGE_LIMIT, was $maxConcurrentPages"
        }
    }

    companion object {
        const val DEFAULT_MAX_CONCURRENT_SOURCES = 5
        const val DEFAULT_MAX_CONCURRENT_PAGES = 5

        val SOURCE_LIMIT: IntRange = 1..10
        val PAGE_LIMIT: IntRange = 1..15
    }
}
