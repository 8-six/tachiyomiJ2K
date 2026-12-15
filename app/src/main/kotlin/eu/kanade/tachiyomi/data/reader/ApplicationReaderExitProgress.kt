package eu.kanade.tachiyomi.data.reader

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Inject
@ContributesBinding(AppScope::class)
class ApplicationReaderExitProgress(
    private val library: LibraryRepository,
    @param:ApplicationScope private val scope: CoroutineScope,
) : ReaderExitProgress {
    override fun save(
        key: WorkKey,
        progress: ProgressSnapshot,
        previous: ProgressSnapshot?,
    ) {
        scope.launch {
            if (library.saveReaderProgress(key = key, progress = progress, previous = previous) == null) {
                Log.w("ReaderExitProgress", "Cannot save progress: entry or chapter is missing or invalid")
            }
        }
    }
}
