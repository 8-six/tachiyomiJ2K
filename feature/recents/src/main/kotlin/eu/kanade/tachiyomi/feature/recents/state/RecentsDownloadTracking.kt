package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * The download buttons for the chapters a screen lists. One queue subscription serves the whole list, and none is
 * made while "Show download button" is Never.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Preferences.downloadButtons(
    downloads: RecentsDownloads,
    chapters: Flow<Set<RecentsDownloadChapter>>,
): Flow<RecentsDownloadButtons> =
    showRecentsDownloads().changes().flatMapLatest { mode ->
        if (mode == ShowRecentsDls.None) {
            flowOf(RecentsDownloadButtons(mode = mode))
        } else {
            chapters
                .distinctUntilChanged()
                .flatMapLatest { requested -> downloads.states(requested) }
                .map { states -> RecentsDownloadButtons(mode = mode, works = states.byWork()) }
        }
    }

internal fun UpdatesItem.downloadChapters(): List<RecentsDownloadChapter> =
    (listOf(chapter) + extraChapters).map { update ->
        RecentsDownloadChapter(work = work.key, chapterPath = update.path)
    }

internal fun HistoryItem.downloadChapters(): List<RecentsDownloadChapter> =
    (listOf(chapter) + extraChapters).map { read ->
        RecentsDownloadChapter(work = work.key, chapterPath = read.path)
    }

// Grouped and All rows show no folded chapters, so only the row's own chapter gets a button.
internal fun RecentsEntry.downloadChapter(): RecentsDownloadChapter =
    when (this) {
        is RecentsEntry.Reading -> RecentsDownloadChapter(work = item.work.key, chapterPath = item.chapter.path)
        is RecentsEntry.NewChapter -> RecentsDownloadChapter(work = item.work.key, chapterPath = item.chapter.path)
        is RecentsEntry.Addition -> RecentsDownloadChapter(work = item.work.key, chapterPath = item.chapter.path)
    }

private fun Map<RecentsDownloadChapter, ChapterDownload>.byWork() =
    entries
        .groupBy(keySelector = { entry -> entry.key.work })
        .mapValues { (_, chapters) -> chapters.associate { entry -> entry.key.chapterPath to entry.value } }
