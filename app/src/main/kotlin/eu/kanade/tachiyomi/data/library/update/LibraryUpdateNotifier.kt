package eu.kanade.tachiyomi.data.library.update

import androidx.work.ForegroundInfo
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateFailure
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip

interface LibraryUpdateNotifier {
    fun foregroundInfo(): ForegroundInfo

    /** May drop updates that come faster than the notification can usefully change. */
    fun showProgress(progress: LibraryUpdateProgress)

    fun dismissProgress()

    /** J2K's warning that a large update may slow or block a source. */
    fun warnLargeUpdate()

    fun showNewChapters(updates: List<LibraryUpdateNewChapters>)

    fun showFailures(failures: List<LibraryUpdateFailure>)

    fun showSkipped(skips: List<LibraryUpdateSkip>)
}
