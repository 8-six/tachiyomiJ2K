package eu.kanade.tachiyomi.domain.browse

sealed interface BrowseSection {
    /** The sources in one group, sorted by language. */
    data object All : BrowseSection

    /** [url] is null for sources whose repository is unknown. */
    data class Repository(
        val url: String?,
    ) : BrowseSection

    data object Local : BrowseSection
}
