package eu.kanade.tachiyomi.ui.browse

import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchViewModelFactory
import eu.kanade.tachiyomi.feature.browse.state.SourceCatalog
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.SourceLibrary
import eu.kanade.tachiyomi.feature.browse.state.SourceSearchHistory
import eu.kanade.tachiyomi.feature.browse.state.SourceServices
import eu.kanade.tachiyomi.feature.browse.state.SourceViewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.robolectric.RuntimeEnvironment

/** The one work [TEST_BROWSE_SOURCE] lists in app tests. */
internal const val TEST_SOURCE_WORK = "Test work"

/** Opens [TEST_BROWSE_SOURCE] over an empty in-memory library. */
internal fun testSourceViewModelFactory(
    preferences: Preferences,
    sources: List<BrowseSource>,
): SourceViewModelFactory = SourceViewModelFactory(testSourceServices(preferences, sources))

/** Searches [TEST_BROWSE_SOURCE] over an empty in-memory library. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testGlobalSearchViewModelFactory(
    preferences: Preferences,
    sources: List<BrowseSource>,
): GlobalSearchViewModelFactory =
    GlobalSearchViewModelFactory(
        services = testSourceServices(preferences, sources),
        icons = noBrowseSourceIcons(),
        clock = BrowseClock { 0L },
        dispatcher = UnconfinedTestDispatcher(),
    )

@Suppress("MissingUseCall") // The in-memory database outlives each ViewModel; the test process drops it.
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testSourceServices(
    preferences: Preferences,
    sources: List<BrowseSource>,
): SourceServices {
    val driver =
        AndroidSqliteDriver(schema = TachiDatabase.Schema, context = RuntimeEnvironment.getApplication(), name = null)
    val database = TachiDatabase(driver)
    val dispatcher = UnconfinedTestDispatcher()

    return SourceServices(
        catalogs = { sourceId -> TestSourceCatalog.takeIf { sourceId == TEST_BROWSE_SOURCE.id } },
        library =
            SourceLibrary(
                library = LibraryRepository(database, dispatcher),
                editing = LibraryEditingRepository(database, dispatcher),
                categories = CategoryRepository(database, dispatcher),
                preferences = preferences,
                downloads = {},
            ),
        history = SourceSearchHistory(preferences = preferences, clock = BrowseClock { 0L }),
        preferences = preferences,
        sources = fixedBrowseSources(sources),
    )
}

private object TestSourceCatalog : SourceCatalog {
    override val name: String = TEST_BROWSE_SOURCE.name
    override val kind: MediaKind = MediaKind.MANGA
    override val hasLatest: Boolean = false
    override val isLocal: Boolean = false
    override val isConfigurable: Boolean = false

    override suspend fun defaultFilters(): List<SourceFilter> = emptyList()

    override suspend fun page(
        section: CatalogSection,
        page: Int,
        filters: List<SourceFilter>,
    ): CatalogPage =
        CatalogPage(
            items =
                listOf(
                    CatalogItem(
                        key = WorkKey(sourceId = TEST_BROWSE_SOURCE.id, path = "/work"),
                        title = TEST_SOURCE_WORK,
                        kind = MediaKind.MANGA,
                    ),
                ),
            hasMore = false,
        )
}
