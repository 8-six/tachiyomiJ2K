package eu.kanade.tachiyomi.ui.importlegacy

import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LegacyImportUiStateTest {
    private val available = LegacyImportUiState.Available(works = 3, categories = 2)
    private val importing = LegacyImportUiState.Importing
    private val report = legacyImportReport(ignored = 1)
    private val done = LegacyImportUiState.Done(report = report)
    private val failed = LegacyImportUiState.Failed(error = LegacyImportError.Locked)
    private val notFound = LegacyImportUiState.NotFound
    private val states =
        listOf(
            LegacyImportUiState.Checking,
            available,
            importing,
            done,
            failed,
            notFound,
            LegacyImportUiState.Dismissed,
        )

    @Test
    fun `open manually starts checking except while importing`() {
        for (state in states) {
            val expected = if (state == importing) importing else LegacyImportUiState.Checking

            assertEquals(expected, state.reduce(LegacyImportEvent.OpenManually))
        }
    }

    @Test
    fun `import clicked starts importing only from available`() {
        for (state in states) {
            val expected = if (state == available) importing else state

            assertEquals(expected, state.reduce(LegacyImportEvent.ImportClicked))
        }
    }

    @Test
    fun `not now dismisses only available`() {
        for (state in states) {
            val expected = if (state == available) LegacyImportUiState.Dismissed else state

            assertEquals(expected, state.reduce(LegacyImportEvent.NotNowClicked))
        }
    }

    @Test
    fun `dismiss request dismisses every state except importing`() {
        for (state in states) {
            val expected = if (state == importing) importing else LegacyImportUiState.Dismissed

            assertEquals(expected, state.reduce(LegacyImportEvent.DismissRequested))
        }
    }

    @Test
    fun `close clicked dismisses done failed and not found`() {
        for (state in states) {
            val expected =
                if (
                    state is LegacyImportUiState.Done ||
                    state is LegacyImportUiState.Failed ||
                    state == notFound
                ) {
                    LegacyImportUiState.Dismissed
                } else {
                    state
                }

            assertEquals(expected, state.reduce(LegacyImportEvent.CloseClicked))
        }
    }

    @Test
    fun `automatic check result applies only while dismissed`() {
        val availableCheck = LegacyImportCheck.Available(version = 30, works = 5, categories = 2)
        val error = LegacyImportError.InvalidData("bad row")

        assertEquals(
            LegacyImportUiState.Dismissed,
            LegacyImportUiState.Dismissed.reduce(
                LegacyImportEvent.AutoCheckCompleted(LegacyImportCheck.Absent),
            ),
        )
        assertEquals(
            LegacyImportUiState.Available(works = 5, categories = 2),
            LegacyImportUiState.Dismissed.reduce(
                LegacyImportEvent.AutoCheckCompleted(availableCheck),
            ),
        )
        assertEquals(
            LegacyImportUiState.Failed(error = error),
            LegacyImportUiState.Dismissed.reduce(
                LegacyImportEvent.AutoCheckCompleted(LegacyImportCheck.Failed(error)),
            ),
        )

        for (state in states.filter { it != LegacyImportUiState.Dismissed }) {
            assertEquals(state, state.reduce(LegacyImportEvent.AutoCheckCompleted(availableCheck)))
        }
    }

    @Test
    fun `manual check completed maps every result only while checking`() {
        val availableCheck = LegacyImportCheck.Available(version = 30, works = 5, categories = 2)
        val error = LegacyImportError.InvalidData("bad row")

        assertEquals(
            notFound,
            LegacyImportUiState.Checking.reduce(
                LegacyImportEvent.CheckCompleted(LegacyImportCheck.Absent),
            ),
        )
        assertEquals(
            LegacyImportUiState.Available(works = 5, categories = 2),
            LegacyImportUiState.Checking.reduce(LegacyImportEvent.CheckCompleted(availableCheck)),
        )
        assertEquals(
            LegacyImportUiState.Failed(error = error),
            LegacyImportUiState.Checking.reduce(
                LegacyImportEvent.CheckCompleted(LegacyImportCheck.Failed(error)),
            ),
        )

        for (state in states.filter { it != LegacyImportUiState.Checking }) {
            assertEquals(state, state.reduce(LegacyImportEvent.CheckCompleted(availableCheck)))
        }
    }

    @Test
    fun `import completed maps every result only while importing`() {
        val error = LegacyImportError.Corrupt

        assertEquals(
            done,
            importing.reduce(LegacyImportEvent.ImportCompleted(LegacyImportResult.Imported(report))),
        )
        assertEquals(
            LegacyImportUiState.Failed(error = error),
            importing.reduce(
                LegacyImportEvent.ImportCompleted(LegacyImportResult.Failed(error)),
            ),
        )

        for (state in states.filter { it != importing }) {
            assertEquals(
                state,
                state.reduce(LegacyImportEvent.ImportCompleted(LegacyImportResult.Imported(report))),
            )
        }
    }
}
