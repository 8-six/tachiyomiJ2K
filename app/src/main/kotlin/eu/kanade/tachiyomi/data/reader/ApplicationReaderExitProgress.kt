package eu.kanade.tachiyomi.data.reader

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Inject
@ContributesBinding(AppScope::class)
class ApplicationReaderExitProgress(
    private val library: LibraryRepository,
    private val tracking: TrackProgressSync,
    @param:ApplicationScope private val scope: CoroutineScope,
) : ReaderExitProgress {
    override fun save(
        key: WorkKey,
        progress: ProgressSnapshot,
        previous: ProgressSnapshot?,
    ) {
        scope.launch { saveIfKept(key, progress, previous) }
    }

    private suspend fun saveIfKept(
        key: WorkKey,
        progress: ProgressSnapshot,
        previous: ProgressSnapshot?,
    ) {
        // Incognito keeps no progress, unless the work has trackers (J2K's hasTrackers).
        if (!tracking.isProgressKept(key)) return

        if (library.saveReaderProgress(key = key, progress = progress, previous = previous) == null) {
            Log.w("ReaderExitProgress", "Cannot save progress: entry or chapter is missing or invalid")
        }
    }
}
