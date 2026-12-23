package eu.kanade.tachiyomi.data.library.update

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateFailure
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip

internal class FakeLibraryUpdateNotifier(
    private val context: Context,
) : LibraryUpdateNotifier {
    var largeWarnings = 0

    val progress = mutableListOf<LibraryUpdateProgress>()
    val newChapters = mutableListOf<List<LibraryUpdateNewChapters>>()
    val failures = mutableListOf<List<LibraryUpdateFailure>>()
    var dismissals = 0

    override fun foregroundInfo(): ForegroundInfo =
        ForegroundInfo(FOREGROUND_ID, NotificationCompat.Builder(context, "test").build())

    override fun showProgress(progress: LibraryUpdateProgress) {
        this.progress.add(progress)
    }

    override fun dismissProgress() {
        dismissals++
    }

    override fun showNewChapters(updates: List<LibraryUpdateNewChapters>) {
        newChapters.add(updates)
    }

    override fun showFailures(failures: List<LibraryUpdateFailure>) {
        this.failures.add(failures)
    }

    override fun warnLargeUpdate() {
        largeWarnings++
    }

    override fun showSkipped(skips: List<LibraryUpdateSkip>) = Unit

    private companion object {
        const val FOREGROUND_ID = 1
    }
}
