package eu.kanade.tachiyomi.feature.reader.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.reader.manga.MangaReaderIoDispatcher
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.CoroutineDispatcher

/** What a manga reader session reads and writes beyond its own state. */
@Inject
data class MangaReaderServices(
    val library: LibraryRepository,
    val editing: LibraryEditingRepository,
    val content: ReaderContentLoader,
    val exitProgress: ReaderExitProgress,
    val preferences: Preferences,
    @param:MangaReaderIoDispatcher val ioDispatcher: CoroutineDispatcher,
)
