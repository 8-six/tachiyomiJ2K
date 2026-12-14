package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.LoadedExtension

/** What one check reads. [isFetchFailed] is true when a repository failed and no extension is on offer. */
data class ExtensionUpdateInput(
    val installed: List<LoadedExtension>,
    val available: List<AvailableExtension>,
    val untrustedPackages: Set<String>,
    val isFetchFailed: Boolean,
)
