package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind

/** A catalogue source as Browse lists it. [kind] is [MediaKind.NOVEL] for LNReader plugin sources only. */
data class BrowseSource(
    val id: Long,
    val name: String,
    val language: String,
    val kind: MediaKind = MediaKind.MANGA,
    val isNsfw: Boolean = false,
    val isLocal: Boolean = false,
    val isLatestSupported: Boolean = false,
    /** Index URL of the extension or plugin repository; null for Local and for unknown repositories. */
    val repository: String? = null,
    val isConfigurable: Boolean = false,
)
