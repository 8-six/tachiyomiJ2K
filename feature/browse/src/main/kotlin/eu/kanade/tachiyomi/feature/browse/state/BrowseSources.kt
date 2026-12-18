package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.BrowseSource
import kotlinx.coroutines.flow.Flow

/** The catalogue sources Browse lists: extension sources, LNReader plugin sources and Local. */
interface BrowseSources {
    val sources: Flow<List<BrowseSource>>

    /**
     * The package of the extension that provides [sourceId], or `lnreader:<id>` for a plugin, for J2K's per-extension
     * incognito; null otherwise.
     */
    fun packageOf(sourceId: Long): String?
}
