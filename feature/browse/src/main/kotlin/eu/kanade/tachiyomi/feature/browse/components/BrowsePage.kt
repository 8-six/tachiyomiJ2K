package eu.kanade.tachiyomi.feature.browse.components

import eu.kanade.tachiyomi.feature.browse.R

/** The tabs of Browse. The sources are its own; the app draws the others, whose screens belong to other features. */
enum class BrowsePage(
    internal val title: Int,
) {
    SOURCES(R.string.browse_sources),
    EXTENSIONS(R.string.browse_extensions),
    REPOSITORIES(R.string.browse_repositories),
    MIGRATION(R.string.browse_migration),
}
