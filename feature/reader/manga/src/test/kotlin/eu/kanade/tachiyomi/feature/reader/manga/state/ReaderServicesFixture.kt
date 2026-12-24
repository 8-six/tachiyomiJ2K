package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDownloads
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistory
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutFiles
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

internal fun testPreferences(store: FakePreferenceStore = FakePreferenceStore()): Preferences =
    Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false))

@Suppress("LongParameterList") // Test fixture: each service has a default so tests override only what they check.
internal fun TestScope.readerServices(
    database: TachiDatabase,
    library: LibraryRepository,
    content: ReaderContentLoader,
    preferences: Preferences = testPreferences(),
    exitProgress: ReaderExitProgress = ReaderExitProgress { _, _, _ -> },
    history: ReaderHistory = ReaderHistory { _, _, _, _ -> },
    tracking: TrackProgressSync = NoTracking,
    downloads: ReaderDownloads = RecordingReaderDownloads(),
    luts: ReaderLutFiles = FakeReaderLutFiles(),
    pageExport: ReaderPageExport = RecordingPageExport(),
    sourceNames: ReaderSourceNames = ReaderSourceNames { null },
): MangaReaderServices =
    MangaReaderServices(
        library = library,
        chapters = ChapterRepository(database = database, ioDispatcher = StandardTestDispatcher(testScheduler)),
        editing = LibraryEditingRepository(database, StandardTestDispatcher(testScheduler)),
        content = content,
        exitProgress = exitProgress,
        history = history,
        preferences = preferences,
        tracking = tracking,
        downloads = downloads,
        luts = luts,
        pageExport = pageExport,
        sourceNames = sourceNames,
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

/** A tracker sync that keeps every session's progress and sends nothing. */
internal object NoTracking : TrackProgressSync {
    override suspend fun isProgressKept(key: WorkKey): Boolean = true

    override fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    ) = Unit

    override fun chaptersMarkedRead(
        key: WorkKey,
        chapterPaths: Collection<String>,
    ) = Unit
}
