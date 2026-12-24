package eu.kanade.tachiyomi.feature.reader.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.feature.reader.manga.MangaReaderIoDispatcher
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDownloads
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistory
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutFiles
import kotlinx.coroutines.CoroutineDispatcher

/** What a manga reader session reads and writes beyond its own state. */
@Inject
@Suppress("LongParameterList") // Metro injects the session's collaborators as one holder.
data class MangaReaderServices(
    val library: LibraryRepository,
    val chapters: ChapterRepository,
    val editing: LibraryEditingRepository,
    val content: ReaderContentLoader,
    val exitProgress: ReaderExitProgress,
    val history: ReaderHistory,
    val preferences: Preferences,
    val tracking: TrackProgressSync,
    val downloads: ReaderDownloads,
    val luts: ReaderLutFiles,
    val pageExport: ReaderPageExport,
    val sourceNames: ReaderSourceNames,
    @param:MangaReaderIoDispatcher val ioDispatcher: CoroutineDispatcher,
)
