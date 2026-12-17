package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

internal fun testPreferences(
    store: FakePreferenceStore = FakePreferenceStore(),
    mode: NovelReadingMode = NovelReadingMode.CHAPTER,
): Preferences {
    store.put(key = "novel_reading_mode", value = mode.preferenceValue)

    return Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false))
}

/** Services for a reader in the one chapter mode unless [preferences] says otherwise. */
internal fun TestScope.novelServices(
    library: LibraryRepository,
    content: ReaderContentLoader,
    preferences: Preferences = testPreferences(),
    exitProgress: ReaderExitProgress = ReaderExitProgress { _, _, _ -> },
): NovelReaderServices =
    NovelReaderServices(
        library = library,
        content = content,
        exitProgress = exitProgress,
        preferences = preferences,
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )
