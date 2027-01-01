package eu.kanade.tachiyomi.feature.browse.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.BrowsedWork
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import kotlinx.coroutines.CoroutineDispatcher

/** An in-memory library, preferences and one fake source, as the browse screen of a source reaches them. */
internal class SourceTestFixture(
    val catalog: FakeSourceCatalog?,
    dispatcher: CoroutineDispatcher,
) : AutoCloseable {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)

    val database = TachiDatabase(driver)
    val editing = LibraryEditingRepository(database, dispatcher)
    val library = LibraryRepository(database, dispatcher)
    val categories = CategoryRepository(database, dispatcher)
    val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
    private var now = 0L
    val history = SourceSearchHistory(preferences = preferences, clock = BrowseClock { ++now })

    /** The source of a test that opens one. */
    val source: FakeSourceCatalog
        get() = checkNotNull(catalog)

    val deletedDownloads = mutableListOf<WorkKey>()

    val services =
        SourceServices(
            catalogs = { sourceId -> catalog?.takeIf { sourceId == FakeSourceCatalog.SOURCE_ID } },
            library =
                SourceLibrary(
                    library = library,
                    editing = editing,
                    categories = categories,
                    preferences = preferences,
                    downloads = { key -> deletedDownloads += key },
                ),
            history = history,
            preferences = preferences,
            sources = FakeBrowseSources(initial = emptyList(), packages = PACKAGES),
        )

    fun viewModel(
        isLatest: Boolean = false,
        initialSearch: SearchHistoryEntry? = null,
    ): SourceViewModel =
        SourceViewModel(
            sourceId = FakeSourceCatalog.SOURCE_ID,
            isLatest = isLatest,
            services = services,
            initialSearch = initialSearch,
        )

    /** Puts a work of another source in the library. */
    suspend fun addToLibrary(
        key: WorkKey,
        title: String,
    ) {
        editing.storeBrowsedWorks(listOf(BrowsedWork(key = key, title = title, kind = MediaKind.MANGA)))
        editing.addToLibrary(
            work = Work(key = key, title = title, kind = MediaKind.MANGA, isFavorite = false),
            categories = emptyList(),
        )
    }

    override fun close() {
        driver.close()
    }

    companion object {
        const val PACKAGE = "eu.kanade.tachiyomi.extension.en.mangadex"
        val PACKAGES = mapOf(FakeSourceCatalog.SOURCE_ID to PACKAGE)
    }
}
