package eu.kanade.tachiyomi.ui.navigation

import android.app.Application
import android.content.Context
import androidx.annotation.StringRes
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.state.LibraryBackupImporter
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModelFactory
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.robolectric.RuntimeEnvironment
import java.lang.reflect.Proxy

internal fun string(
    @StringRes id: Int,
): String = RuntimeEnvironment.getApplication().getString(id)

internal fun withDatabase(block: (TachiDatabase) -> Unit) {
    val application = RuntimeEnvironment.getApplication() as Application
    val driver = AndroidSqliteDriver(TachiDatabase.Schema, application, null)

    driver.use { block(TachiDatabase(it)) }
}

internal fun graphWithSettings(): AppGraph {
    val context = RuntimeEnvironment.getApplication()
    val shared = context.getSharedPreferences("nav-display-${System.nanoTime()}", Context.MODE_PRIVATE)
    val settingsViewModel =
        SettingsViewModel(
            Preferences(AndroidPreferenceStore(shared), PreferenceDefaults()),
        )

    return fakeGraph(settingsViewModel = { settingsViewModel })
}

internal fun unusedGraph(): AppGraph =
    fakeGraph(
        settingsViewModel = { error("Unexpected SettingsGraph.getSettingsViewModel access") },
    )

@OptIn(ExperimentalCoroutinesApi::class)
internal fun graphWithLibrary(
    database: TachiDatabase,
    settingsViewModel: () -> SettingsViewModel = {
        error("Unexpected SettingsGraph.getSettingsViewModel access")
    },
): AppGraph {
    database.libraryQueries.insertWork(
        source_id = 1L,
        path = "/blue",
        title = "Blue Period",
        kind = MediaKind.MANGA.name,
        favorite = true,
        artist = null,
        author = null,
        description = null,
        status = 0,
        thumbnail_url = null,
        date_added = 0,
        chapter_flags = 0,
        viewer_flags = 0,
    )
    val workId =
        database.libraryQueries
            .workByKey(source_id = 1L, path = "/blue")
            .executeAsOne()
            .id

    database.libraryQueries.insertChapter(
        work_id = workId,
        path = "/blue/1",
        title = "Chapter 1",
        source_order = 0L,
        position = 0,
        read = false,
        bookmarked = false,
    )

    val dispatcher = UnconfinedTestDispatcher()
    val library = LibraryRepository(database, dispatcher)
    val categories = CategoryRepository(database = database, ioDispatcher = dispatcher)
    val context = RuntimeEnvironment.getApplication()
    val shared = context.getSharedPreferences("nav-library-${System.nanoTime()}", Context.MODE_PRIVATE)
    val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults(isDynamicColorAvailable = false))
    val libraryViewModel =
        LibraryViewModel(
            preferences = preferences,
            library = library,
            categories = categories,
            importer = LibraryBackupImporter { Result.failure(IllegalStateException("unused")) },
            defaultDispatcher = dispatcher,
        )
    val entryViewModelFactory = EntryViewModelFactory(library = library)

    return fakeGraph(
        settingsViewModel = settingsViewModel,
        libraryViewModel = { libraryViewModel },
        entryViewModelFactory = { entryViewModelFactory },
    )
}

private fun fakeGraph(
    settingsViewModel: () -> SettingsViewModel = {
        error("Unexpected SettingsGraph.getSettingsViewModel access")
    },
    libraryViewModel: () -> LibraryViewModel = {
        error("Unexpected LibraryGraph.getLibraryViewModel access")
    },
    entryViewModelFactory: () -> EntryViewModelFactory = {
        error("Unexpected EntryGraph.getEntryViewModelFactory access")
    },
): AppGraph =
    Proxy.newProxyInstance(
        AppGraph::class.java.classLoader,
        arrayOf(
            AppGraph::class.java,
            SettingsGraph::class.java,
            LibraryGraph::class.java,
            EntryGraph::class.java,
        ),
    ) { proxy, method, args ->
        when (method.name) {
            "equals" -> proxy === args?.firstOrNull()
            "hashCode" -> System.identityHashCode(proxy)
            "toString" -> "FakeAppGraph"
            "getSettingsViewModel" -> settingsViewModel()
            "getLibraryViewModel" -> libraryViewModel()
            "getEntryViewModelFactory" -> entryViewModelFactory()
            else -> error("Unexpected ${method.declaringClass.simpleName}.${method.name} access")
        }
    } as AppGraph
