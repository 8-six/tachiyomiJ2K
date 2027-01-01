package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.flow.Flow

/** The library's works that lost their source; the app backs it with the library and the sources it loaded. */
interface MissingSources {
    /** Again on every change of the library or of what is installed, and not before the extensions are loaded. */
    val sources: Flow<List<MissingSource>>

    /** How many works of the library come from each source, by its id. */
    val works: Flow<Map<Long, Int>>
}
