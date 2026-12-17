package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

internal fun testPreferences(store: FakePreferenceStore = FakePreferenceStore()): Preferences =
    Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false))

internal fun TestScope.readerServices(
    database: TachiDatabase,
    library: LibraryRepository,
    content: ReaderContentLoader,
    preferences: Preferences = testPreferences(),
    exitProgress: ReaderExitProgress = ReaderExitProgress { _, _, _ -> },
): MangaReaderServices =
    MangaReaderServices(
        library = library,
        editing = LibraryEditingRepository(database, StandardTestDispatcher(testScheduler)),
        content = content,
        exitProgress = exitProgress,
        preferences = preferences,
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )
