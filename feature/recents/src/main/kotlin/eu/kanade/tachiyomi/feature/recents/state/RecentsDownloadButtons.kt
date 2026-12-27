package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.domain.download.ChapterDownload

/** The download buttons of a whole screen: J2K's `show_dls_in_recents` and the queue state per work. */
@Immutable
data class RecentsDownloadButtons(
    val mode: ShowRecentsDls = ShowRecentsDls.None,
    val works: Map<WorkKey, Map<String, ChapterDownload>> = emptyMap(),
)

// Rows take only their own work, so a progress tick recomposes the rows of that work alone.
fun RecentsDownloadButtons.forWork(key: WorkKey): RecentsWorkDownloads =
    RecentsWorkDownloads(mode = mode, chapters = works[key].orEmpty())
