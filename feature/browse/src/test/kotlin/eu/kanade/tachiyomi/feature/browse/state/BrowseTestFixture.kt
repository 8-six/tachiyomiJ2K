package eu.kanade.tachiyomi.feature.browse.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import kotlinx.coroutines.CoroutineDispatcher

/** An in-memory library, preferences and one [FakeSourceCatalog] for each source, as the Browse tab reaches them. */
internal class BrowseTestFixture(
    sources: FakeBrowseSources,
    private val dispatcher: CoroutineDispatcher,
) : AutoCloseable {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val database = TachiDatabase(driver)

    var now = NOW
    val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
    val catalogs = listOf(MANGADEX, BATO).associate { it.id to FakeSourceCatalog(name = it.name, sourceId = it.id) }
    val shelves =
        SourceShelves(
            catalogs = { sourceId -> catalogs[sourceId] },
            clock = { now },
            dispatcher = dispatcher,
        )

    private val services =
        SourceServices(
            catalogs = { sourceId -> catalogs[sourceId] },
            library =
                SourceLibrary(
                    library = LibraryRepository(database, dispatcher),
                    editing = LibraryEditingRepository(database, dispatcher),
                    categories = CategoryRepository(database, dispatcher),
                    preferences = preferences,
                    downloads = {},
                ),
            history = SourceSearchHistory(preferences = preferences, clock = BrowseClock { now }),
            preferences = preferences,
            sources = sources,
        )

    val mangaDex: FakeSourceCatalog = catalogs.getValue(MANGADEX.id)

    fun viewModel(): BrowseViewModel =
        BrowseViewModel(
            services = services,
            shelves = shelves,
            icons = FakeBrowseSourceIcons(mapOf(MANGADEX.id to ICON)),
            clock = BrowseClock { now },
            defaultDispatcher = dispatcher,
        )

    override fun close() {
        driver.close()
    }

    companion object {
        const val NOW = 1_000L
        const val ICON = "https://repo.example/icon/mangadex.png"
    }
}
