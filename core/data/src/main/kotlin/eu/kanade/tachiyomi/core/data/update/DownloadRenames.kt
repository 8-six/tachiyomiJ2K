package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.ChapterRename
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Keeps downloads findable when a source renames what they are named after: the work and its chapters. */
interface DownloadRenames {
    suspend fun renameWork(
        key: WorkKey,
        oldTitle: String,
        title: String,
    )

    suspend fun renameChapters(
        key: WorkKey,
        workTitle: String,
        chapters: List<ChapterRename>,
    )
}

/** Call it once the new names are stored: stopping there would leave the downloads under the old ones. */
internal suspend fun DownloadRenames?.follow(
    key: WorkKey,
    workTitle: String,
    result: ChapterSyncResult,
) {
    if (this != null && result.renamed.isNotEmpty()) {
        withContext(NonCancellable) {
            renameChapters(key = key, workTitle = workTitle, chapters = result.renamed)
        }
    }
}
