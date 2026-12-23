package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind

/**
 * One online search. [sourceIds] keeps J2K's chosen migration sources in their order; null searches every
 * installed source of the kind. [excludedSourceId] is the work's own source.
 */
data class MigrationOnlineSearchRequest(
    val query: String,
    val author: String?,
    val kind: MediaKind,
    val excludedSourceId: Long,
    val sourceIds: List<Long>? = null,
) {
    /** J2K leaves the work's own source out, unless it is the only one picked: a site may have changed its links. */
    val isOwnSourceSearched: Boolean
        get() = sourceIds?.singleOrNull() == excludedSourceId
}
