package eu.kanade.tachiyomi.data.reader

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.track.isIncognitoFor
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Keeps the reading history, except in incognito, where J2K keeps none even for a work with trackers. */
@Inject
@ContributesBinding(AppScope::class)
class ApplicationReaderHistory(
    private val history: HistoryRepository,
    private val preferences: Preferences,
    private val sources: BrowseSources,
    @param:ApplicationScope private val scope: CoroutineScope,
) : ReaderHistory {
    override fun add(
        key: WorkKey,
        chapterPath: String,
        readAt: Long,
        durationMillis: Long,
    ) {
        if (preferences.isIncognitoFor(sourceId = key.sourceId, sources = sources)) return

        scope.launch {
            history.addReading(key = key, chapterPath = chapterPath, readAt = readAt, durationMillis = durationMillis)
        }
    }
}
