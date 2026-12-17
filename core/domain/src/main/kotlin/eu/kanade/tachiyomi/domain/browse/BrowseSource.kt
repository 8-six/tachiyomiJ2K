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
    /** Language of the extension that provides the source; null for plugin and Local sources, which have none. */
    val extensionLanguage: String? = null,
    /** True when every source of the extension is "all"; J2K also treats a source without extension as all-only. */
    val isExtensionAllOnly: Boolean = true,
    /** Index URL of the extension or plugin repository; null for Local and for unknown repositories. */
    val repository: String? = null,
    val isConfigurable: Boolean = false,
)
