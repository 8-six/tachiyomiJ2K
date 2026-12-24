package eu.kanade.tachiyomi.feature.reader.novel.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.feature.reader.novel.NovelReaderIoDispatcher
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDownloads
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistory
import kotlinx.coroutines.CoroutineDispatcher

/** What a novel reader session reads and writes beyond its own state. */
@Inject
@Suppress("LongParameterList") // Metro injects the session's collaborators as one holder.
data class NovelReaderServices(
    val library: LibraryRepository,
    val chapters: ChapterRepository,
    val editing: LibraryEditingRepository,
    val content: ReaderContentLoader,
    val exitProgress: ReaderExitProgress,
    val history: ReaderHistory,
    val preferences: Preferences,
    val tracking: TrackProgressSync,
    val downloads: ReaderDownloads,
    val highlights: NovelHighlightStore,
    val fonts: NovelFontFiles,
    val images: NovelImageExport,
    @param:NovelReaderIoDispatcher val ioDispatcher: CoroutineDispatcher,
)
