package eu.kanade.tachiyomi.feature.browse.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences

/** What the browse screen of a source reaches: the source itself, the library, the search history and settings. */
@Inject
data class SourceServices(
    val catalogs: SourceCatalogs,
    val library: SourceLibrary,
    val history: SourceSearchHistory,
    val preferences: Preferences,
    val sources: BrowseSources,
)
