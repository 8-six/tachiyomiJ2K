package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloadAmount
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloads

/** The library's download port for shell tests that never download. */
internal object UnusedLibraryDownloads : LibraryDownloads {
    override suspend fun download(
        keys: Set<WorkKey>,
        amount: LibraryDownloadAmount,
    ): Int = 0

    override suspend fun deleteDownloads(keys: Set<WorkKey>): Int = 0

    override fun deleteDownloadsDetached(keys: Set<WorkKey>) = Unit
}
