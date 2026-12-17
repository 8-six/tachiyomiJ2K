package eu.kanade.tachiyomi.domain.browse

sealed interface BrowseSection {
    data object Pinned : BrowseSection

    data object LastUsed : BrowseSection

    /** [code] is the raw source language: "" and "other" are both Other, "all" is All; the UI owns the labels. */
    data class Language(
        val code: String,
    ) : BrowseSection

    /** [url] is null for sources whose repository is unknown. */
    data class Repository(
        val url: String?,
    ) : BrowseSection

    data object Local : BrowseSection
}
