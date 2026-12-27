package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

// J2K's `delete_removed_chapters`.
private const val ASK = 0
private const val ALWAYS_KEEP = 1
private const val ALWAYS_DELETE = 2

/** What J2K does with the downloads of chapters a refresh removed: deletes, keeps or asks, as the setting says. */
internal class RemovedDownloadsRule(
    private val key: WorkKey,
    private val preferences: Preferences,
    private val downloads: EntryDownloads,
) {
    /** Returns the question to put to the user, or null when the setting already answers it. */
    suspend fun onRemoved(removed: RemovedDownloads): RemovedDownloads? {
        if (removed.paths.isEmpty()) return null

        return when (preferences.deleteRemovedChapters().get()) {
            ALWAYS_DELETE -> {
                downloads.deleteRemoved(key = key, chapterPaths = removed.paths)
                null
            }

            ASK -> {
                removed
            }

            else -> {
                null
            }
        }
    }

    suspend fun answer(
        removed: RemovedDownloads,
        isDeleted: Boolean,
        isRemembered: Boolean,
    ) {
        if (isRemembered) {
            preferences.deleteRemovedChapters().set(if (isDeleted) ALWAYS_DELETE else ALWAYS_KEEP)
        }

        if (isDeleted) downloads.deleteRemoved(key = key, chapterPaths = removed.paths)
    }
}

/** The downloaded chapters of [state] that are among [removed]. */
internal fun downloadedAmong(
    state: EntryUiState,
    removed: List<String>,
): RemovedDownloads {
    val gone = removed.toSet()
    val rows =
        state.chapters.filter { row ->
            row.path in gone && state.downloads[row.path]?.status == ChapterDownloadStatus.DOWNLOADED
        }

    return RemovedDownloads(paths = rows.map { row -> row.path }, titles = rows.map { row -> row.title })
}
