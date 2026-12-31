package eu.kanade.tachiyomi.ui.main

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModel
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.track.FakeTrackProgressSync
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.BrowseGraph
import eu.kanade.tachiyomi.feature.browse.screens.BROWSE_SCREEN_TAG
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.categories.CategoriesViewModel
import eu.kanade.tachiyomi.feature.library.state.LibraryBackupImporter
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import eu.kanade.tachiyomi.feature.more.state.MoreViewModel
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupViewModel
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel
import eu.kanade.tachiyomi.feature.settings.state.ShizukuInstallCheck
import eu.kanade.tachiyomi.ui.browse.testBrowseViewModel
import eu.kanade.tachiyomi.ui.browse.testSourceCategorySettingsViewModel
import eu.kanade.tachiyomi.ui.importlegacy.FakeLegacyImport
import eu.kanade.tachiyomi.ui.importlegacy.FakePreferenceStore
import eu.kanade.tachiyomi.ui.importlegacy.LEGACY_IMPORT_PROMPT_DISMISSED_KEY
import eu.kanade.tachiyomi.ui.importlegacy.LegacyImportViewModel
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import eu.kanade.tachiyomi.ui.navigation.IdleBackupRunner
import eu.kanade.tachiyomi.ui.navigation.IdleDatabaseExporter
import eu.kanade.tachiyomi.ui.navigation.idleSettingsAdvancedViewModel
import eu.kanade.tachiyomi.ui.navigation.openSettingsFromBrowse
import eu.kanade.tachiyomi.ui.updater.idleAppUpdateViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.lang.reflect.Proxy
import eu.kanade.tachiyomi.core.ui.R as UiR
import eu.kanade.tachiyomi.feature.settings.R as SettingsR

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MainScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var driver: AndroidSqliteDriver
    private lateinit var database: TachiDatabase
    private lateinit var repository: LibraryRepository
    private lateinit var legacyImport: FakeLegacyImport
    private lateinit var preferenceStore: FakePreferenceStore
    private lateinit var preferences: Preferences
    private lateinit var graph: AppGraph
    private val ioDispatcher = UnconfinedTestDispatcher()
    private var legacyImportViewModelCreations = 0

    @Suppress("MissingUseCall") // Closed in tearDown after each test.
    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()

        driver = AndroidSqliteDriver(TachiDatabase.Schema, context, null)
        database = TachiDatabase(driver)
        repository = LibraryRepository(database, ioDispatcher)
        legacyImport = FakeLegacyImport()
        preferenceStore = FakePreferenceStore()
        val shared = context.getSharedPreferences("main-screen-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
        graph = createGraph()
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `first open with a legacy library shows the dialog over the library`() {
        showMainScreen()

        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_title)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(R.string.legacy_import_title)).assertIsDisplayed()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
        assertEquals(1, legacyImport.checkCalls)
    }

    @Test
    fun `first open with favorite works stays silent`() {
        insertWork(sourceId = 1L, path = "/existing", title = "Existing Work")

        showMainScreen()

        composeRule.waitUntilAtLeastOneExists(
            hasContentDescription("Existing Work", substring = true),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(R.string.legacy_import_title)).assertDoesNotExist()
        assertEquals(0, legacyImport.checkCalls)
    }

    @Test
    fun `first open with a stored dismissal stays silent`() {
        preferenceStore =
            FakePreferenceStore(
                mapOf(LEGACY_IMPORT_PROMPT_DISMISSED_KEY to true),
            )

        showMainScreen()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(R.string.legacy_import_title)).assertDoesNotExist()
        assertEquals(0, legacyImport.checkCalls)
        assertEquals(1, legacyImportViewModelCreations)
    }

    @Test
    fun `first open without a legacy database stays silent`() {
        legacyImport.checkResult = LegacyImportCheck.Absent

        showMainScreen()
        composeRule.waitUntil(timeoutMillis = 5_000) { legacyImport.checkCalls == 1 }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(R.string.legacy_import_title)).assertDoesNotExist()
    }

    @Test
    fun `not now persists the dismissal and the manual entry still opens`() {
        preferences.startingTab().set(-3)

        showMainScreen()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_title)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(R.string.legacy_import_action_not_now)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            preferenceStore.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get()
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(R.string.legacy_import_title)).assertDoesNotExist()
        assertTrue(preferenceStore.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get())

        navigateToAdvancedSettings()
        composeRule.onNodeWithText(string(SettingsR.string.settings_import_legacy)).performClick()

        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_title)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(R.string.legacy_import_title)).assertIsDisplayed()
        assertEquals(2, legacyImport.checkCalls)
    }

    @Test
    fun `activity recreation keeps importing without repeating the check`() {
        showMainScreen()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_title)),
            timeoutMillis = 5_000,
        )
        val gate = CompletableDeferred<Unit>()

        legacyImport.importGate = gate
        composeRule
            .onNode(hasText(string(R.string.legacy_import_action_import)) and hasAnyAncestor(isDialog()))
            .performClick()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_importing)),
            timeoutMillis = 5_000,
        )
        assertEquals(1, legacyImport.checkCalls)
        assertEquals(1, legacyImport.importCalls)
        assertEquals(1, legacyImportViewModelCreations)

        composeRule.activityRule.scenario.recreate()
        showMainScreen()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(R.string.legacy_import_importing)).assertIsDisplayed()
        assertEquals(1, legacyImport.checkCalls)
        assertEquals(1, legacyImport.importCalls)
        assertEquals(1, legacyImportViewModelCreations)

        composeRule.runOnIdle { gate.complete(Unit) }
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(UiR.string.ui_close)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(UiR.string.ui_close)).assertIsDisplayed()
        assertEquals(1, legacyImport.importCalls)
    }

    @Test
    fun `settings advanced opens the dialog and back closes it before navigating`() {
        preferences.startingTab().set(-3)
        preferenceStore =
            FakePreferenceStore(
                mapOf(LEGACY_IMPORT_PROMPT_DISMISSED_KEY to true),
            )

        showMainScreen()
        composeRule.waitUntilAtLeastOneExists(
            hasTestTag(BROWSE_SCREEN_TAG),
            timeoutMillis = 5_000,
        )
        navigateToAdvancedSettings()
        composeRule.onNodeWithText(string(SettingsR.string.settings_import_legacy)).performClick()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_title)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(R.string.legacy_import_title)).assertIsDisplayed()

        pressDialogBack()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText(string(R.string.legacy_import_title))).fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithText(string(SettingsR.string.settings_import_legacy)).assertIsDisplayed()
        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertDoesNotExist()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertExists()
        composeRule.onNodeWithText(string(SettingsR.string.settings_import_legacy)).assertDoesNotExist()
    }

    @Test
    fun `manual open without a legacy database shows the not found message`() {
        preferences.startingTab().set(-3)
        preferenceStore =
            FakePreferenceStore(
                mapOf(LEGACY_IMPORT_PROMPT_DISMISSED_KEY to true),
            )
        legacyImport.checkResult = LegacyImportCheck.Absent

        showMainScreen()
        composeRule.waitUntilAtLeastOneExists(
            hasTestTag(BROWSE_SCREEN_TAG),
            timeoutMillis = 5_000,
        )
        navigateToAdvancedSettings()
        composeRule.onNodeWithText(string(SettingsR.string.settings_import_legacy)).performClick()

        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_not_found)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(R.string.legacy_import_not_found)).assertIsDisplayed()

        composeRule.onNodeWithText(string(UiR.string.ui_close)).performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText(string(R.string.legacy_import_not_found))).fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithText(string(SettingsR.string.settings_import_legacy)).assertIsDisplayed()
    }

    @Test
    fun `library refreshes after importing the legacy database`() {
        showMainScreen()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(R.string.legacy_import_title)),
            timeoutMillis = 5_000,
        )
        legacyImport.onImport = {
            insertWork(sourceId = 1L, path = "/imported", title = "Imported Work")
        }

        composeRule
            .onNode(hasText(string(R.string.legacy_import_action_import)) and hasAnyAncestor(isDialog()))
            .performClick()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(UiR.string.ui_close)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(UiR.string.ui_close)).performClick()

        composeRule.waitUntilAtLeastOneExists(
            hasContentDescription("Imported Work", substring = true),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithContentDescription("Imported Work", substring = true).assertIsDisplayed()
        assertEquals(1, legacyImport.importCalls)
    }

    private fun showMainScreen() {
        composeRule.setContent {
            MainScreen(graph = graph)
        }
    }

    private fun navigateToAdvancedSettings() {
        composeRule.openSettingsFromBrowse()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(SettingsR.string.settings_appearance)),
            timeoutMillis = 5_000,
        )
        composeRule.onNodeWithText(string(SettingsR.string.settings_advanced)).performScrollTo().performClick()
        composeRule.waitUntilAtLeastOneExists(
            hasText(string(SettingsR.string.settings_import_legacy)),
            timeoutMillis = 5_000,
        )
    }

    private fun pressDialogBack() {
        lateinit var dialog: ComponentDialog

        composeRule.runOnIdle {
            dialog = ShadowDialog.getLatestDialog() as ComponentDialog
        }

        composeRule.runOnIdle {
            dialog.onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun insertWork(
        sourceId: Long,
        path: String,
        title: String,
    ) {
        database.libraryQueries.insertWork(
            source_id = sourceId,
            path = path,
            title = title,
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
                .workByKey(source_id = sourceId, path = path)
                .executeAsOne()
                .id

        database.libraryQueries.insertChapter(
            work_id = workId,
            path = "$path/1",
            title = "Chapter 1",
            source_order = 0L,
            position = 0,
            read = false,
            bookmarked = false,
        )
    }

    @Suppress("LongMethod") // One answer per graph accessor that the main tabs reach.
    private fun createGraph(): AppGraph {
        val interfaces =
            arrayOf(
                AppGraph::class.java,
                SettingsGraph::class.java,
                LibraryGraph::class.java,
                BrowseGraph::class.java,
            )

        return Proxy.newProxyInstance(
            AppGraph::class.java.classLoader,
            interfaces,
        ) { proxy, method, args ->
            when (method.name) {
                "equals" -> {
                    proxy === args?.firstOrNull()
                }

                "hashCode" -> {
                    System.identityHashCode(proxy)
                }

                "toString" -> {
                    "FakeMainGraph"
                }

                "getMainViewModel" -> {
                    MainViewModel(
                        preferences = preferences,
                        navigationBadges = { emptyFlow() },
                    )
                }

                "getLegacyImportViewModel" -> {
                    legacyImportViewModelCreations += 1
                    LegacyImportViewModel(
                        legacyImport = legacyImport,
                        library = repository,
                        preferenceStore = preferenceStore,
                        ioDispatcher = ioDispatcher,
                    )
                }

                "getSettingsViewModel" -> {
                    SettingsViewModel(preferences, ShizukuInstallCheck { true })
                }

                "getSettingsBackupViewModel" -> {
                    SettingsBackupViewModel(IdleBackupRunner(), IdleDatabaseExporter())
                }

                "getLibraryViewModel" -> {
                    libraryViewModel()
                }

                "getBrowseViewModel" -> {
                    testBrowseViewModel(preferences = preferences)
                }

                "getMoreViewModel" -> {
                    MoreViewModel(preferences)
                }

                "getAppUpdateViewModel" -> {
                    idleAppUpdateViewModel()
                }

                else -> {
                    settingsPageViewModel(method.name) ?: error("Unexpected ${method.name} access")
                }
            }
        } as AppGraph
    }

    // The view models only a settings page or the library's panel asks for.
    private fun settingsPageViewModel(name: String): ViewModel? =
        when (name) {
            "getSettingsAdvancedViewModel" -> idleSettingsAdvancedViewModel(preferences)
            "getCategoriesViewModel" -> categoriesViewModel()
            "getSourceCategorySettingsViewModel" -> testSourceCategorySettingsViewModel(preferences = preferences)
            else -> null
        }

    private fun categoriesViewModel(): CategoriesViewModel =
        CategoriesViewModel(
            categories = CategoryRepository(database = database, ioDispatcher = ioDispatcher),
            library = repository,
            editing = LibraryEditingRepository(database = database, ioDispatcher = ioDispatcher),
            preferences = preferences,
        )

    private fun libraryViewModel(): LibraryViewModel =
        LibraryViewModel(
            preferences = preferences,
            library = repository,
            categories = CategoryRepository(database = database, ioDispatcher = ioDispatcher),
            editing = LibraryEditingRepository(database = database, ioDispatcher = ioDispatcher),
            importer = LibraryBackupImporter { Result.failure(IllegalStateException("unused")) },
            downloads = UnusedLibraryDownloads,
            updates = UnusedLibraryUpdateStarter,
            links = { null },
            tracking = FakeTrackProgressSync(),
            defaultDispatcher = ioDispatcher,
        )

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
