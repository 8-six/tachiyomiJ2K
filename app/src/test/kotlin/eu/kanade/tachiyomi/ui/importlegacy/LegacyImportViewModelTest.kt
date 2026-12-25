package eu.kanade.tachiyomi.ui.importlegacy

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger

@OptIn(ExperimentalCoroutinesApi::class)
class LegacyImportViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `first open with an available library shows its counts without checking state`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val viewModel = fixture.viewModel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)

                val states = mutableListOf<LegacyImportUiState>()
                val collector =
                    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                        viewModel.state.toList(states)
                    }

                advanceUntilIdle()
                collector.cancel()

                assertEquals(LegacyImportUiState.Available(works = 3, categories = 2), viewModel.state.value)
                assertEquals(
                    listOf(
                        LegacyImportUiState.Dismissed,
                        LegacyImportUiState.Available(works = 3, categories = 2),
                    ),
                    states,
                )
                assertFalse(LegacyImportUiState.Checking in states)
                assertEquals(1, fixture.legacyImport.checkCalls)
            }
        }

    @Test
    fun `first open with favorite works stays dismissed without showing checking`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                seedFavorite(fixture.library)
                val viewModel = fixture.viewModel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)

                val states = mutableListOf<LegacyImportUiState>()
                val collector =
                    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                        viewModel.state.toList(states)
                    }

                advanceUntilIdle()
                collector.cancel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
                assertEquals(listOf<LegacyImportUiState>(LegacyImportUiState.Dismissed), states)
                assertFalse(LegacyImportUiState.Checking in states)
                assertEquals(0, fixture.legacyImport.checkCalls)
            }
        }

    @Test
    fun `first open with a stored dismissal stays dismissed without showing checking`() =
        runTest(main.testDispatcher) {
            withFixture(preferences = mapOf(LEGACY_IMPORT_PROMPT_DISMISSED_KEY to true)) { fixture ->
                val viewModel = fixture.viewModel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)

                val states = mutableListOf<LegacyImportUiState>()
                val collector =
                    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                        viewModel.state.toList(states)
                    }

                advanceUntilIdle()
                collector.cancel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
                assertEquals(listOf<LegacyImportUiState>(LegacyImportUiState.Dismissed), states)
                assertFalse(LegacyImportUiState.Checking in states)
                assertEquals(0, fixture.legacyImport.checkCalls)
            }
        }

    @Test
    fun `an absent legacy database dismisses silently without showing checking`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                fixture.legacyImport.checkResult = LegacyImportCheck.Absent
                val viewModel = fixture.viewModel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)

                val states = mutableListOf<LegacyImportUiState>()
                val collector =
                    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                        viewModel.state.toList(states)
                    }

                advanceUntilIdle()
                collector.cancel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
                assertEquals(listOf<LegacyImportUiState>(LegacyImportUiState.Dismissed), states)
                assertFalse(LegacyImportUiState.Checking in states)
                assertEquals(1, fixture.legacyImport.checkCalls)
            }
        }

    @Test
    fun `a failed legacy check shows the typed error`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val error = LegacyImportError.UnsupportedVersion(version = 31)

                fixture.legacyImport.checkResult = LegacyImportCheck.Failed(error)
                val viewModel = fixture.viewModel()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Failed(error = error), viewModel.state.value)
                assertEquals(1, fixture.legacyImport.checkCalls)
            }
        }

    @Test
    fun `an unexpected check failure logs with stack trace and maps to a typed io error`() {
        val failure = IllegalStateException("disk error")
        val records =
            captureLogs {
                runTest(main.testDispatcher) {
                    withFixture { fixture ->
                        fixture.legacyImport.checkFailure = failure
                        val viewModel = fixture.viewModel()

                        advanceUntilIdle()

                        assertEquals(
                            LegacyImportUiState.Failed(error = LegacyImportError.Io("disk error")),
                            viewModel.state.value,
                        )
                    }
                }
            }

        assertSame(failure, records.single().thrown)
    }

    @Test
    fun `a preference read failure logs and stays dismissed without checking`() {
        val failure = IllegalStateException("preferences unavailable")
        val records =
            captureLogs {
                runTest(main.testDispatcher) {
                    withFixture { fixture ->
                        fixture.preferences.readFailure = failure
                        val viewModel = fixture.viewModel()

                        advanceUntilIdle()

                        assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
                        assertEquals(0, fixture.legacyImport.checkCalls)
                    }
                }
            }

        val record = records.single()

        assertTrue(record.thrown is IllegalStateException)
        assertEquals(failure.message, record.thrown?.message)
        assertTrue(record.thrown?.stackTrace?.isNotEmpty() == true)
    }

    @Test
    fun `a favorite read failure logs and stays dismissed without checking`() {
        val records =
            captureLogs {
                runTest(main.testDispatcher) {
                    withFixture { fixture ->
                        fixture.driver.close()
                        val viewModel = fixture.viewModel()

                        advanceUntilIdle()

                        assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
                        assertEquals(0, fixture.legacyImport.checkCalls)
                    }
                }
            }

        assertTrue(records.single().thrown != null)
    }

    @Test
    fun `importing moves to done and persists the dismissal`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val report = legacyImportReport(ignored = 2)
                val gate = CompletableDeferred<Unit>()

                fixture.legacyImport.importGate = gate
                fixture.legacyImport.importResult = LegacyImportResult.Imported(report)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LegacyImportEvent.ImportClicked)
                runCurrent()

                assertEquals(LegacyImportUiState.Importing, viewModel.state.value)
                assertEquals(1, fixture.legacyImport.importCalls)

                gate.complete(Unit)
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Done(report = report), viewModel.state.value)
                assertTrue(fixture.preferences.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get())

                viewModel.onEvent(LegacyImportEvent.CloseClicked)

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
            }
        }

    @Test
    fun `double tapping import starts only one import`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val report = legacyImportReport()
                val gate = CompletableDeferred<Unit>()

                fixture.legacyImport.importGate = gate
                fixture.legacyImport.importResult = LegacyImportResult.Imported(report)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LegacyImportEvent.ImportClicked)
                viewModel.onEvent(LegacyImportEvent.ImportClicked)
                runCurrent()

                assertEquals(LegacyImportUiState.Importing, viewModel.state.value)
                assertEquals(1, fixture.legacyImport.importCalls)

                gate.complete(Unit)
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Done(report = report), viewModel.state.value)
            }
        }

    @Test
    fun `manual open during importing is ignored`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val report = legacyImportReport()
                val gate = CompletableDeferred<Unit>()

                fixture.legacyImport.importGate = gate
                fixture.legacyImport.importResult = LegacyImportResult.Imported(report)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LegacyImportEvent.ImportClicked)
                runCurrent()
                viewModel.onEvent(LegacyImportEvent.OpenManually)
                runCurrent()

                assertEquals(LegacyImportUiState.Importing, viewModel.state.value)
                assertEquals(1, fixture.legacyImport.checkCalls)
                assertEquals(1, fixture.legacyImport.importCalls)

                gate.complete(Unit)
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Done(report = report), viewModel.state.value)
            }
        }

    @Test
    fun `a stale check result does not overwrite a newer state`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val firstCheck = CompletableDeferred<LegacyImportCheck>()

                fixture.legacyImport.checkGates[1] = firstCheck
                fixture.legacyImport.checkResult = LegacyImportCheck.Absent
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
                assertEquals(1, fixture.legacyImport.checkCalls)

                viewModel.onEvent(LegacyImportEvent.OpenManually)

                assertEquals(LegacyImportUiState.Checking, viewModel.state.value)

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.NotFound, viewModel.state.value)
                assertEquals(2, fixture.legacyImport.checkCalls)

                firstCheck.complete(LegacyImportCheck.Available(version = 30, works = 9, categories = 9))
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.NotFound, viewModel.state.value)
            }
        }

    @Test
    fun `a failed import shows the typed error without dismissing`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val error = LegacyImportError.Io("write failed")

                fixture.legacyImport.importResult = LegacyImportResult.Failed(error)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LegacyImportEvent.ImportClicked)
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Failed(error = error), viewModel.state.value)
                assertFalse(fixture.preferences.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get())
            }
        }

    @Test
    fun `an unexpected import failure logs with stack trace and maps to a typed io error`() {
        val failure = IllegalStateException("disk full")
        val records =
            captureLogs {
                runTest(main.testDispatcher) {
                    withFixture { fixture ->
                        fixture.legacyImport.importFailure = failure
                        val viewModel = fixture.viewModel()

                        advanceUntilIdle()
                        viewModel.onEvent(LegacyImportEvent.ImportClicked)
                        advanceUntilIdle()

                        assertEquals(
                            LegacyImportUiState.Failed(error = LegacyImportError.Io("disk full")),
                            viewModel.state.value,
                        )
                    }
                }
            }

        assertSame(failure, records.single().thrown)
    }

    @Test
    fun `cancellation during import propagates instead of becoming a failure`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                fixture.legacyImport.importFailure = CancellationException("cancelled")
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LegacyImportEvent.ImportClicked)
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Importing, viewModel.state.value)
                assertFalse(fixture.preferences.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get())
            }
        }

    @Test
    fun `not now persists the dismissal and a new view model does not ask again`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val first = fixture.viewModel()

                advanceUntilIdle()
                first.onEvent(LegacyImportEvent.NotNowClicked)
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Dismissed, first.state.value)
                assertTrue(fixture.preferences.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get())

                val second = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Dismissed, second.state.value)
                assertEquals(1, fixture.legacyImport.checkCalls)
            }
        }

    @Test
    fun `dismissing available without choosing does not persist and asks again later`() =
        runTest(main.testDispatcher) {
            withFixture { fixture ->
                val first = fixture.viewModel()

                advanceUntilIdle()
                first.onEvent(LegacyImportEvent.DismissRequested)
                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Dismissed, first.state.value)
                assertFalse(fixture.preferences.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get())

                val second = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Available(works = 3, categories = 2), second.state.value)
                assertEquals(2, fixture.legacyImport.checkCalls)
            }
        }

    @Test
    fun `manual open checks even after dismissal and with favorite works`() =
        runTest(main.testDispatcher) {
            withFixture(preferences = mapOf(LEGACY_IMPORT_PROMPT_DISMISSED_KEY to true)) { fixture ->
                seedFavorite(fixture.library)
                fixture.legacyImport.checkResult =
                    LegacyImportCheck.Available(version = 29, works = 4, categories = 1)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
                assertEquals(0, fixture.legacyImport.checkCalls)

                viewModel.onEvent(LegacyImportEvent.OpenManually)

                assertEquals(LegacyImportUiState.Checking, viewModel.state.value)

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.Available(works = 4, categories = 1), viewModel.state.value)
                assertEquals(1, fixture.legacyImport.checkCalls)
                assertTrue(fixture.preferences.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get())
            }
        }

    @Test
    fun `manual open with an absent legacy database reports not found`() =
        runTest(main.testDispatcher) {
            withFixture(preferences = mapOf(LEGACY_IMPORT_PROMPT_DISMISSED_KEY to true)) { fixture ->
                fixture.legacyImport.checkResult = LegacyImportCheck.Absent
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LegacyImportEvent.OpenManually)

                assertEquals(LegacyImportUiState.Checking, viewModel.state.value)

                advanceUntilIdle()

                assertEquals(LegacyImportUiState.NotFound, viewModel.state.value)
                assertEquals(1, fixture.legacyImport.checkCalls)

                viewModel.onEvent(LegacyImportEvent.CloseClicked)

                assertEquals(LegacyImportUiState.Dismissed, viewModel.state.value)
            }
        }

    private suspend fun withFixture(
        preferences: Map<String, Boolean> = emptyMap(),
        block: suspend (Fixture) -> Unit,
    ) {
        // Another test's class loader may have registered the driver, which this one then does not see.
        Class.forName("org.sqlite.JDBC")
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val ioDispatcher = StandardTestDispatcher(main.testDispatcher.scheduler)
            val database = TachiDatabase(driver)
            val preferenceStore = FakePreferenceStore(preferences)
            val legacyImport = FakeLegacyImport()
            val fixture =
                Fixture(
                    driver = driver,
                    legacyImport = legacyImport,
                    library = LibraryRepository(database = database, ioDispatcher = ioDispatcher),
                    preferences = preferenceStore,
                    ioDispatcher = ioDispatcher,
                )

            block(fixture)
        }
    }

    private fun captureLogs(block: () -> Unit): List<LogRecord> {
        val logger = Logger.getLogger(LegacyImportViewModel::class.java.name)
        val records = mutableListOf<LogRecord>()
        val handler =
            object : Handler() {
                override fun publish(record: LogRecord) {
                    records += record
                }

                override fun flush() = Unit

                override fun close() = Unit
            }

        handler.level = Level.ALL
        logger.addHandler(handler)

        try {
            block()
        } finally {
            logger.removeHandler(handler)
        }

        return records
    }

    private suspend fun seedFavorite(library: LibraryRepository) {
        library.restore(
            LibraryState(
                works =
                    listOf(
                        WorkRecord(
                            work =
                                Work(
                                    key = WorkKey(sourceId = 1L, path = "/favorite"),
                                    title = "Favorite",
                                    kind = MediaKind.MANGA,
                                    isFavorite = true,
                                ),
                        ),
                    ),
            ),
        )
    }

    private class Fixture(
        val driver: JdbcSqliteDriver,
        val legacyImport: FakeLegacyImport,
        val library: LibraryRepository,
        val preferences: FakePreferenceStore,
        val ioDispatcher: TestDispatcher,
    ) {
        fun viewModel(): LegacyImportViewModel =
            LegacyImportViewModel(
                legacyImport = legacyImport,
                library = library,
                preferenceStore = preferences,
                ioDispatcher = ioDispatcher,
            )
    }
}
