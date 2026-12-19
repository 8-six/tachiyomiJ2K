package eu.kanade.tachiyomi.data.entry

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.manga.state.EntryLocalFiles
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Asks Local whether a work's chapter files are EPUB books; any other source's works never are. */
@Inject
@ContributesBinding(AppScope::class)
class AppEntryLocalFiles(
    localRoots: LocalRoots,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : EntryLocalFiles {
    private val localSource by lazy { LocalSource(roots = localRoots, ioDispatcher = ioDispatcher) }

    override suspend fun isEpub(key: WorkKey): Boolean =
        key.sourceId == LocalSource.ID &&
            withContext(ioDispatcher) {
                // A folder that cannot be read now, such as one whose grant is gone, offers no "Read as".
                runCatching { localSource.isEpub(SManga.create().apply { url = key.path }) }.getOrDefault(false)
            }
}
