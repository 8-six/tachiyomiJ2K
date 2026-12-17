package eu.kanade.tachiyomi.feature.downloads

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageViewModel
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsViewModel

/** Merged into the app graph; the navigation entries read the ViewModels from it. */
@ContributesTo(AppScope::class)
interface DownloadsGraph {
    val downloadsViewModel: DownloadsViewModel
    val downloadStorageViewModel: DownloadStorageViewModel
}
