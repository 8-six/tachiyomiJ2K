package eu.kanade.tachiyomi.feature.browse.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import kotlinx.coroutines.CoroutineDispatcher

/** An in-memory library, preferences and one [GatedSourceCatalog] for each source, as global search reaches them. */
internal class GlobalSearchTestFixture(
    sources: List<BrowseSource>,
    private val dispatcher: CoroutineDispatcher,
) : AutoCloseable {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val database = TachiDatabase(driver)
    private var now = 0L

    val editing = LibraryEditingRepository(database, dispatcher)
    val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
    val history = SourceSearchHistory(preferences = preferences, clock = BrowseClock { ++now })
    val sources = FakeBrowseSources(initial = sources, packages = sources.associate { it.id to "pkg.${it.id}" })
    val catalogs = sources.associate { source -> source.id to GatedSourceCatalog(sourceId = source.id) }

    val deletedDownloads = mutableListOf<WorkKey>()

    val services =
        SourceServices(
            catalogs = { sourceId -> catalogs[sourceId] },
            library =
                SourceLibrary(
                    library = LibraryRepository(database, dispatcher),
                    editing = editing,
                    categories = CategoryRepository(database, dispatcher),
                    preferences = preferences,
                    downloads = { key -> deletedDownloads += key },
                ),
            history = history,
            preferences = preferences,
            sources = this.sources,
        )

    fun catalog(source: BrowseSource): GatedSourceCatalog = catalogs.getValue(source.id)

    fun viewModel(
        query: String,
        extensionFilter: String? = null,
    ): GlobalSearchViewModel =
        GlobalSearchViewModel(
            initialQuery = query,
            services = services,
            coordinator = GlobalSearchCoordinator(dispatcher),
            icons = FakeBrowseSourceIcons(emptyMap()),
            clock = BrowseClock { 1_000L },
            extensionFilter = extensionFilter,
        )

    override fun close() {
        driver.close()
    }
}
