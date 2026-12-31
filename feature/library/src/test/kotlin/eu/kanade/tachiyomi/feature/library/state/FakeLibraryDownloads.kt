package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Records what the library asked the download queue to do; [queued] is what each download returns. */
internal class FakeLibraryDownloads(
    private val queued: Int = 0,
) : LibraryDownloads {
    val downloaded = mutableListOf<Set<WorkKey>>()
    val amounts = mutableListOf<LibraryDownloadAmount>()
    val deleted = mutableListOf<Set<WorkKey>>()
    val detached = mutableListOf<Set<WorkKey>>()

    override suspend fun download(
        keys: Set<WorkKey>,
        amount: LibraryDownloadAmount,
    ): Int {
        downloaded += keys
        amounts += amount

        return queued
    }

    override suspend fun deleteDownloads(keys: Set<WorkKey>): Int {
        deleted += keys

        return 0
    }

    override fun deleteDownloadsDetached(keys: Set<WorkKey>) {
        detached += keys
    }
}
