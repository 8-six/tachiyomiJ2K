package eu.kanade.tachiyomi.ui.navigation

import android.app.Application
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.data.merge.MergedLibraryUpdateSource
import eu.kanade.tachiyomi.core.data.merge.MergedSource
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.data.update.SourceChapterSync
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.entry.CoverChoicePrefetch
import eu.kanade.tachiyomi.data.track.FakeTrackProgressSync
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.feature.browse.BrowseGraph
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_MORE_TAG
import eu.kanade.tachiyomi.feature.downloads.DownloadsGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.categories.CategoriesViewModel
import eu.kanade.tachiyomi.feature.library.state.LibraryBackupImporter
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloadAmount
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloads
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.state.CoverAccents
import eu.kanade.tachiyomi.feature.manga.state.CoverFile
import eu.kanade.tachiyomi.feature.manga.state.EntryDetailsService
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloads
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubResult
import eu.kanade.tachiyomi.feature.manga.state.EntryLibraryIndexSource
import eu.kanade.tachiyomi.feature.manga.state.EntryLinkChapter
import eu.kanade.tachiyomi.feature.manga.state.EntryLinks
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryMetadata
import eu.kanade.tachiyomi.feature.manga.state.EntryRefresher
import eu.kanade.tachiyomi.feature.manga.state.EntryServices
import eu.kanade.tachiyomi.feature.manga.state.EntrySourceSuggestionsCache
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionSearch
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsLoader
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsViewModelFactory
import eu.kanade.tachiyomi.feature.manga.state.EntrySyncResult
import eu.kanade.tachiyomi.feature.manga.state.EntryTrackerSuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModelFactory
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesViewModelFactory
import eu.kanade.tachiyomi.feature.manga.state.SuggestedWork
import eu.kanade.tachiyomi.feature.manga.state.SuggestionTracker
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipts
import eu.kanade.tachiyomi.feature.more.MoreGraph
import eu.kanade.tachiyomi.feature.more.components.MORE_MENU_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.more.state.MoreViewModel
import eu.kanade.tachiyomi.feature.recents.RecentsGraph
import eu.kanade.tachiyomi.feature.recents.SystemRecentsClock
import eu.kanade.tachiyomi.feature.recents.state.HistoryViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsViewModel
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupViewModel
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel
import eu.kanade.tachiyomi.feature.settings.state.ShizukuInstallCheck
import eu.kanade.tachiyomi.feature.tracking.TrackingGraph
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginSessions
import eu.kanade.tachiyomi.feature.tracking.state.TrackerSources
import eu.kanade.tachiyomi.feature.tracking.state.TrackersViewModel
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetViewModelFactory
import eu.kanade.tachiyomi.feature.tracking.state.WorkTracking
import eu.kanade.tachiyomi.ui.browse.testBrowseViewModel
import eu.kanade.tachiyomi.ui.browse.testGlobalSearchViewModelFactory
import eu.kanade.tachiyomi.ui.browse.testLocalFoldersViewModel
import eu.kanade.tachiyomi.ui.browse.testSourceCategorySettingsViewModel
import eu.kanade.tachiyomi.ui.browse.testSourceSettingsViewModelFactory
import eu.kanade.tachiyomi.ui.browse.testSourceViewModelFactory
import eu.kanade.tachiyomi.ui.browse.testSourcesFilterViewModel
import eu.kanade.tachiyomi.ui.main.UnusedLibraryUpdateStarter
import eu.kanade.tachiyomi.ui.updater.idleAppUpdateViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.robolectric.RuntimeEnvironment
import java.lang.reflect.Proxy
import eu.kanade.tachiyomi.feature.recents.R as RecentsR

internal fun string(
    @StringRes id: Int,
): String = RuntimeEnvironment.getApplication().getString(id)

/** Opens Settings from the Browse overflow menu. */
internal fun SemanticsNodeInteractionsProvider.openSettingsFromBrowse() {
    onNodeWithTag(BROWSE_MORE_TAG).performClick()
    onNodeWithTag(MORE_MENU_SETTINGS_TAG).performClick()
}

internal fun withDatabase(block: (TachiDatabase) -> Unit) {
    val application = RuntimeEnvironment.getApplication() as Application
    val driver = AndroidSqliteDriver(TachiDatabase.Schema, application, null)

    driver.use { block(TachiDatabase(it)) }
}

internal fun graphWithSettings(): AppGraph {
    val settingsViewModel = testSettingsViewModel()

    return fakeGraph(settingsViewModel = { settingsViewModel })
}

internal fun testSettingsViewModel(): SettingsViewModel {
    val context = RuntimeEnvironment.getApplication()
    val shared = context.getSharedPreferences("nav-display-${System.nanoTime()}", Context.MODE_PRIVATE)

    return SettingsViewModel(
        Preferences(AndroidPreferenceStore(shared), PreferenceDefaults()),
        ShizukuInstallCheck { true },
    )
}

/** An empty library that tells when the ViewModel of the Recents tab is created. */
internal fun graphWithRecents(onViewModelCreate: () -> Unit): AppGraph =
    fakeGraph(
        recentsViewModel = {
            onViewModelCreate()
            emptyRecentsViewModel()
        },
    )

internal fun unusedGraph(): AppGraph =
    fakeGraph(
        settingsViewModel = { error("Unexpected SettingsGraph.getSettingsViewModel access") },
    )

/** A graph whose Browse tab lists [sources]; nothing else in it is used. */
internal fun graphWithSources(sources: List<BrowseSource>): AppGraph = fakeGraph(browseSources = sources)

@OptIn(ExperimentalCoroutinesApi::class)
internal fun graphWithLibrary(
    database: TachiDatabase,
    settingsViewModel: () -> SettingsViewModel = {
        error("Unexpected SettingsGraph.getSettingsViewModel access")
    },
    sources: List<BrowseSource> = emptyList(),
): AppGraph {
    database.insertFavorite(path = "/blue", title = BLUE_PERIOD, kind = MediaKind.MANGA)
    database.insertFavorite(path = "/mysteries", title = LORD_OF_MYSTERIES, kind = MediaKind.NOVEL)

    val dispatcher = UnconfinedTestDispatcher()
    val library = LibraryRepository(database, dispatcher)
    val categories = CategoryRepository(database = database, ioDispatcher = dispatcher)
    val context = RuntimeEnvironment.getApplication()
    val shared = context.getSharedPreferences("nav-library-${System.nanoTime()}", Context.MODE_PRIVATE)
    val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults(isDynamicColorAvailable = false))
    // Like the app graph, every library entry gets its own ViewModel, so leaving one clears only it.
    val libraryViewModel = {
        LibraryViewModel(
            preferences = preferences,
            library = library,
            categories = categories,
            editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
            importer = LibraryBackupImporter { Result.failure(IllegalStateException("unused")) },
            downloads = UnusedLibraryDownloads,
            updates = UnusedLibraryUpdateStarter,
            links = { null },
            trackers = { emptyList() },
            tracking = FakeTrackProgressSync(),
            defaultDispatcher = dispatcher,
        )
    }

    val entryViewModelFactory =
        EntryViewModelFactory(
            library = library,
            editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
            coverReader = { CoverFile.Unreadable },
            services =
                EntryServices(
                    chapters = ChapterRepository(database = database, ioDispatcher = dispatcher),
                    categories = categories,
                    preferences = preferences,
                    downloads = noEntryDownloads(),
                    links = noEntryLinks(),
                    refresher = noEntryRefresher(database, dispatcher),
                    tracking = FakeTrackProgressSync(),
                    epub = { _, _, _ -> EntryEpubResult.NothingToExport },
                    localFiles = { false },
                    metadata = noEntryMetadata(),
                    pictures = { false },
                ),
            defaultDispatcher = dispatcher,
            accents = CoverAccents(),
        )

    val trackingSheetViewModelFactory = noTrackingSheet(library, database, dispatcher)
    val suggestionsViewModelFactory =
        noSuggestions(preferences = preferences, library = library, database = database, dispatcher = dispatcher)

    return fakeGraph(
        settingsViewModel = settingsViewModel,
        libraryViewModel = libraryViewModel,
        categoriesViewModel = { categoriesViewModel(database, dispatcher, preferences) },
        entryViewModelFactory = { entryViewModelFactory },
        entrySuggestionsViewModelFactory = { suggestionsViewModelFactory },
        trackingSheetViewModelFactory = { trackingSheetViewModelFactory },
        mergedSourcesViewModelFactory = { mergedSources(database, dispatcher) },
        browseSources = sources,
    )
}

// The members have no installed source: a merged work is put together from what they have stored.
private fun mergedSources(
    database: TachiDatabase,
    dispatcher: CoroutineDispatcher,
): MergedSourcesViewModelFactory {
    val sources =
        MergedLibraryUpdateSource(
            sources = noUpdateSource(),
            merged = MergedSource(database = database, sources = noUpdateSource(), ioDispatcher = dispatcher),
            mergedName = "Merged",
        )

    return MergedSourcesViewModelFactory(
        repository = MergeRepository(database, dispatcher),
        sources = sources,
        refresher =
            EntryRefresher(
                source = sources,
                chapterSync = SourceChapterSync(database = database, ioDispatcher = dispatcher),
                webIssues = { null },
            ),
        downloads = noEntryDownloads(),
    )
}

// Off, so opening a work asks no tracker.
private fun categoriesViewModel(
    database: TachiDatabase,
    dispatcher: CoroutineDispatcher,
    preferences: Preferences,
): CategoriesViewModel =
    CategoriesViewModel(
        categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
        library = LibraryRepository(database = database, ioDispatcher = dispatcher),
        editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
        preferences = preferences,
    )

private fun noCoverChoicePrefetch(): CoverChoicePrefetch =
    CoverChoicePrefetch(
        metadata = noEntryMetadata(),
        preferences = morePreferences().apply { precacheCoverChoices().set(0) },
        network = { false },
        download = {},
    )

private fun noEntryMetadata(): EntryMetadata =
    object : EntryMetadata {
        override suspend fun lookup(key: WorkKey): EntryLookup = EntryLookup()

        override suspend fun cover(url: String): CoverChange = CoverChange.Keep

        override suspend fun services(key: WorkKey): List<EntryDetailsService> = emptyList()

        override suspend fun sync(key: WorkKey): EntrySyncResult = EntrySyncResult.NO_SOURCES

        override suspend fun follow(
            key: WorkKey,
            onAsked: () -> Unit,
        ): Boolean = false

        override suspend fun refreshTracking(key: WorkKey): Boolean = true
    }

// The seeded works have no installed source, so the details screen searches no suggestions.
private fun noEntrySuggestionSearch(): EntrySuggestionSearch =
    object : EntrySuggestionSearch {
        override suspend fun search(
            sourceId: Long,
            query: String,
        ): List<EntrySuggestion>? = null

        override fun isNetworkAllowed(isUnmeteredOnly: Boolean): Boolean = false
    }

// The seeded works have no installed source and are tracked nowhere, so nothing is suggested.
private fun noSuggestions(
    preferences: Preferences,
    library: LibraryRepository,
    database: TachiDatabase,
    dispatcher: CoroutineDispatcher,
): EntrySuggestionsViewModelFactory =
    EntrySuggestionsViewModelFactory(
        loader =
            EntrySuggestionsLoader(
                search = noEntrySuggestionSearch(),
                trackers = noTrackerSuggestions(),
                cache = EntrySourceSuggestionsCache(),
                preferences = preferences,
            ),
        editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
        libraryIndex = EntryLibraryIndexSource(library = library, tracking = TrackingRepository(database, dispatcher)),
    )

// The seeded works are tracked nowhere, so no tracker suggests or relates anything.
private fun noTrackerSuggestions(): EntryTrackerSuggestions =
    object : EntryTrackerSuggestions {
        override suspend fun trackers(
            work: SuggestedWork,
            isNetworkAllowed: Boolean,
        ): List<SuggestionTracker> = emptyList()

        override suspend fun recommendations(
            work: SuggestedWork,
            trackerId: Int,
            isNetworkAllowed: Boolean,
        ): List<EntrySuggestion>? = null

        override suspend fun allRecommendations(
            work: SuggestedWork,
            isNetworkAllowed: Boolean,
        ): List<EntrySuggestion>? = null

        override suspend fun relations(
            work: SuggestedWork,
            isNetworkAllowed: Boolean,
        ): List<EntrySuggestion>? = null
    }

// The seeded works have no installed source: the details screen shows them as stored, with nothing to download.
private fun noEntryDownloads(): EntryDownloads =
    object : EntryDownloads {
        override fun states(
            key: WorkKey,
            chapterPaths: Set<String>,
        ): Flow<Map<String, ChapterDownload>> = flowOf(emptyMap())

        override suspend fun run(
            key: WorkKey,
            chapterPaths: List<String>,
            action: ChapterDownloadAction,
        ) = Unit

        override suspend fun deleteRemoved(
            key: WorkKey,
            chapterPaths: List<String>,
        ) = Unit
    }

private fun noEntryLinks(): EntryLinks =
    object : EntryLinks {
        override suspend fun workUrl(key: WorkKey): String? = null

        override suspend fun chapterUrl(
            key: WorkKey,
            chapter: EntryLinkChapter,
        ): String? = null
    }

private fun noEntryRefresher(
    database: TachiDatabase,
    dispatcher: CoroutineDispatcher,
): EntryRefresher =
    EntryRefresher(
        source = noUpdateSource(),
        chapterSync = SourceChapterSync(database = database, ioDispatcher = dispatcher),
        webIssues = { null },
    )

private fun noUpdateSource(): LibraryUpdateSource =
    object : LibraryUpdateSource {
        override fun isAvailable(sourceId: Long): Boolean = false

        override fun sourceName(sourceId: Long): String? = null

        override suspend fun details(key: WorkKey): SourceWorkDetails = error("No source is installed")

        override suspend fun chapters(key: WorkKey): List<SourceChapter> = error("No source is installed")
    }

/** The manga seeded by [graphWithLibrary]; the library tab shows it. */
internal const val BLUE_PERIOD = "Blue Period"

/** The novel seeded by [graphWithLibrary]; only the novels tab shows it. */
internal const val LORD_OF_MYSTERIES = "Lord of Mysteries"

// A favorite work with one unread chapter.
private fun TachiDatabase.insertFavorite(
    path: String,
    title: String,
    kind: MediaKind,
) {
    libraryQueries.insertWork(
        source_id = 1L,
        path = path,
        title = title,
        kind = kind.name,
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
    val workId = libraryQueries.workByKey(source_id = 1L, path = path).executeAsOne().id

    libraryQueries.insertChapter(
        work_id = workId,
        path = "$path/1",
        title = "Chapter 1",
        source_order = 0L,
        position = 0,
        read = false,
        bookmarked = false,
    )
}

// One stand-in for each graph member a test may reach; the proxy answers one branch per member.
@Suppress("LongParameterList", "CyclomaticComplexMethod")
private fun fakeGraph(
    settingsViewModel: () -> SettingsViewModel = {
        error("Unexpected SettingsGraph.getSettingsViewModel access")
    },
    libraryViewModel: () -> LibraryViewModel = {
        error("Unexpected LibraryGraph.getLibraryViewModel access")
    },
    categoriesViewModel: () -> CategoriesViewModel = { error("Unexpected getCategoriesViewModel access") },
    entryViewModelFactory: () -> EntryViewModelFactory = {
        error("Unexpected EntryGraph.getEntryViewModelFactory access")
    },
    entrySuggestionsViewModelFactory: () -> EntrySuggestionsViewModelFactory = {
        error("Unexpected EntryGraph.getEntrySuggestionsViewModelFactory access")
    },
    trackingSheetViewModelFactory: () -> TrackingSheetViewModelFactory = {
        error("Unexpected TrackingGraph.getTrackingSheetViewModelFactory access")
    },
    mergedSourcesViewModelFactory: () -> MergedSourcesViewModelFactory = {
        error("Unexpected EntryGraph.getMergedSourcesViewModelFactory access")
    },
    recentsViewModel: () -> RecentsViewModel = ::emptyRecentsViewModel,
    browseSources: List<BrowseSource> = emptyList(),
): AppGraph =
    Proxy.newProxyInstance(
        AppGraph::class.java.classLoader,
        arrayOf(
            AppGraph::class.java,
            SettingsGraph::class.java,
            LibraryGraph::class.java,
            EntryGraph::class.java,
            RecentsGraph::class.java,
            BrowseGraph::class.java,
            DownloadsGraph::class.java,
            TrackingGraph::class.java,
            MoreGraph::class.java,
        ),
    ) { proxy, method, args ->
        when (method.name) {
            "equals" -> {
                proxy === args?.firstOrNull()
            }

            "hashCode" -> {
                System.identityHashCode(proxy)
            }

            "toString" -> {
                "FakeAppGraph"
            }

            "getSettingsViewModel" -> {
                settingsViewModel()
            }

            "getSettingsBackupViewModel" -> {
                SettingsBackupViewModel(IdleBackupRunner(), IdleDatabaseExporter())
            }

            "getSettingsAdvancedViewModel" -> {
                idleSettingsAdvancedViewModel(morePreferences())
            }

            "getLibraryViewModel" -> {
                libraryViewModel()
            }

            "getEntryViewModelFactory" -> {
                entryViewModelFactory()
            }

            "getEntrySuggestionsViewModelFactory" -> {
                entrySuggestionsViewModelFactory()
            }

            "getMergedSourcesViewModelFactory" -> {
                mergedSourcesViewModelFactory()
            }

            "getTrackingSheetViewModelFactory" -> {
                trackingSheetViewModelFactory()
            }

            "getRecentsViewModel" -> {
                recentsViewModel()
            }

            "getHistoryViewModel" -> {
                emptyHistoryViewModel()
            }

            else -> {
                otherMember(name = method.name, sources = browseSources, categories = categoriesViewModel)
                    ?: error("Unexpected ${method.declaringClass.simpleName}.${method.name} access")
            }
        }
    } as AppGraph

private val noMigrationReceipts = MigrationReceipts()

private fun otherMember(
    name: String,
    sources: List<BrowseSource>,
    categories: () -> CategoriesViewModel,
): Any? =
    when (name) {
        "getCategoriesViewModel" -> categories()
        "getAppUpdateViewModel" -> idleAppUpdateViewModel()
        "getMoreViewModel" -> MoreViewModel(morePreferences())
        "getTrackersViewModel" -> noTrackersViewModel()
        "getCoverChoicePrefetch" -> noCoverChoicePrefetch()
        "getMigrationReceipts" -> noMigrationReceipts
        else -> browseMember(name = name, sources = sources)
    }

@OptIn(ExperimentalCoroutinesApi::class)
private fun noTrackersViewModel(): TrackersViewModel {
    val dispatcher = UnconfinedTestDispatcher()
    val noSources =
        object : TrackerSources {
            override fun className(sourceId: Long): String? = null

            override fun installedClassNames(): Set<String> = emptySet()
        }

    val catalog = TrackerCatalog(services = emptyList(), sources = noSources)

    return TrackersViewModel(
        preferences = morePreferences(),
        catalog = catalog,
        sessions = TrackerLoginSessions(catalog, CoroutineScope(dispatcher), dispatcher),
        ioDispatcher = dispatcher,
    )
}

private fun morePreferences(): Preferences {
    val context = RuntimeEnvironment.getApplication()
    val shared = context.getSharedPreferences("nav-more-${System.nanoTime()}", Context.MODE_PRIVATE)

    return Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
}

// The BrowseGraph members, each over its own preferences; null for a member of another graph.
private fun browseMember(
    name: String,
    sources: List<BrowseSource>,
): Any? =
    when (name) {
        "getBrowseViewModel" -> testBrowseViewModel(browsePreferences(), sources)
        "getSourceCategorySettingsViewModel" -> testSourceCategorySettingsViewModel(browsePreferences(), sources)
        "getSourcesFilterViewModel" -> testSourcesFilterViewModel(browsePreferences(), sources)
        "getLocalFoldersViewModel" -> testLocalFoldersViewModel(browsePreferences())
        "getSourceSettingsViewModelFactory" -> testSourceSettingsViewModelFactory()
        "getSourceViewModelFactory" -> testSourceViewModelFactory(browsePreferences(), sources)
        "getGlobalSearchViewModelFactory" -> testGlobalSearchViewModelFactory(browsePreferences(), sources)
        else -> null
    }

/** Shown by the Recents tab of a graph with no recent reading, updates or additions. */
internal val NO_RECENTS: String
    get() = string(RecentsR.string.recents_empty)

// The Recents tab reads its own empty in-memory database, so every graph can open it; the ViewModel
// closes the database when it is cleared.
@Suppress("MissingUseCall") // The driver lives as long as the ViewModel, which closes it.
@OptIn(ExperimentalCoroutinesApi::class)
private fun emptyRecentsViewModel(): RecentsViewModel {
    val driver =
        AndroidSqliteDriver(
            schema = TachiDatabase.Schema,
            context = RuntimeEnvironment.getApplication(),
            name = null,
        )
    val database = TachiDatabase(driver)
    val dispatcher = UnconfinedTestDispatcher()

    return RecentsViewModel(
        preferences = recentsPreferences(),
        recents = RecentsRepository(database, dispatcher),
        library = LibraryRepository(database, dispatcher),
        downloads = UnusedRecentsDownloads,
        libraryUpdates = UnusedLibraryUpdateStarter,
        clock = SystemRecentsClock(),
        defaultDispatcher = dispatcher,
    ).apply { addCloseable(driver) }
}

@Suppress("MissingUseCall") // The driver lives as long as the ViewModel, which closes it.
@OptIn(ExperimentalCoroutinesApi::class)
private fun emptyHistoryViewModel(): HistoryViewModel {
    val driver =
        AndroidSqliteDriver(
            schema = TachiDatabase.Schema,
            context = RuntimeEnvironment.getApplication(),
            name = null,
        )
    val database = TachiDatabase(driver)
    val dispatcher = UnconfinedTestDispatcher()

    return HistoryViewModel(
        preferences = recentsPreferences(),
        recents = RecentsRepository(database, dispatcher),
        history = HistoryRepository(database, dispatcher),
        clock = SystemRecentsClock(),
        defaultDispatcher = dispatcher,
    ).apply { addCloseable(driver) }
}

private fun recentsPreferences(): Preferences {
    val shared =
        RuntimeEnvironment
            .getApplication()
            .getSharedPreferences("nav-recents-${System.nanoTime()}", Context.MODE_PRIVATE)

    return Preferences(AndroidPreferenceStore(shared), PreferenceDefaults(isDynamicColorAvailable = false))
}

private fun browsePreferences(): Preferences {
    val shared =
        RuntimeEnvironment
            .getApplication()
            .getSharedPreferences("nav-browse-${System.nanoTime()}", Context.MODE_PRIVATE)

    return Preferences(AndroidPreferenceStore(shared), PreferenceDefaults(isDynamicColorAvailable = false))
}

private object UnusedLibraryDownloads : LibraryDownloads {
    override suspend fun download(
        keys: Set<WorkKey>,
        amount: LibraryDownloadAmount,
    ): Int = 0

    override suspend fun deleteDownloads(keys: Set<WorkKey>): Int = 0

    override fun deleteDownloadsDetached(keys: Set<WorkKey>) = Unit
}

private fun noTrackerSources(): TrackerSources =
    object : TrackerSources {
        override fun className(sourceId: Long): String? = null

        override fun installedClassNames(): Set<String> = emptySet()
    }

// No tracker is set up, so the details screen's tracking button counts none.
private fun noTrackingSheet(
    library: LibraryRepository,
    database: TachiDatabase,
    dispatcher: CoroutineDispatcher,
): TrackingSheetViewModelFactory =
    TrackingSheetViewModelFactory(
        catalog = TrackerCatalog(services = emptyList(), sources = noTrackerSources()),
        tracking =
            WorkTracking(
                library = library,
                history = HistoryRepository(database, dispatcher),
                tracking = TrackingRepository(database = database, ioDispatcher = dispatcher),
                listener = { _, _ -> },
            ),
        refresher = OfflineTrackRefresher,
        sessions =
            TrackerLoginSessions(
                TrackerCatalog(services = emptyList(), sources = noTrackerSources()),
                CoroutineScope(dispatcher),
                dispatcher,
            ),
        ioDispatcher = dispatcher,
    )
