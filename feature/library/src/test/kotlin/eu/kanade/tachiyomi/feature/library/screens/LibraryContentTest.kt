package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibraryRow
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class LibraryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val loaded =
        LibraryUiState(
            isLoading = false,
            rows =
                listOf(
                    LibraryRow(
                        key = WorkKey(sourceId = 1L, path = "/a"),
                        title = "Blue Period",
                        kind = MediaKind.MANGA,
                        readCount = 3,
                        totalCount = 60,
                    ),
                    LibraryRow(
                        key = WorkKey(sourceId = 2L, path = "/b"),
                        title = "A Will Eternal",
                        kind = MediaKind.NOVEL,
                        readCount = 1,
                        totalCount = 1,
                    ),
                ),
            importStatus = LibraryImportStatus.Done(works = 2, chapters = 61, skipped = 0),
        )

    @Test
    fun rowsShowKindAndProgressAndTheImportResult() {
        show(loaded)

        composeRule.onNodeWithText("Manga · 3 of 60 chapters read").assertExists()
        composeRule.onNodeWithText("Novel · 1 of 1 chapter read").assertExists()
        composeRule.onNodeWithText("Restored 2 entries and 61 chapters. Skipped items: 0.").assertExists()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun `brazilian portuguese shows translated texts`() {
        show(loaded)

        composeRule.onNodeWithText("Mangá · 3 de 60 capítulos lidos").assertExists()
        composeRule.onNodeWithText("Novel · 1 de 1 capítulo lido").assertExists()
        composeRule.onNodeWithText("Restaurado 2 entradas e 61 capítulos. Itens ignorados: 0.").assertExists()
    }

    @Test
    fun dismissingTheResultSendsAnEvent() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithText("Dismiss").performClick()

        assertEquals(listOf(LibraryEvent.ImportStatusDismissed), events)
    }

    @Test
    fun clickingARowOpensTheEntry() {
        val clicked = mutableListOf<WorkKey>()

        show(loaded, onEntryClick = { clicked += it })
        composeRule.onNodeWithText("Blue Period").performClick()

        assertEquals(listOf(WorkKey(sourceId = 1L, path = "/a")), clicked)
    }

    @Test
    fun importIsDisabledWhileAnImportRuns() {
        show(LibraryUiState(isLoading = false, importStatus = LibraryImportStatus.Running))

        composeRule.onNodeWithText("Import backup").assertIsNotEnabled()
    }

    @Test
    fun libraryLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun libraryDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: LibraryUiState,
        darkTheme: Boolean = false,
        onEvent: (LibraryEvent) -> Unit = {},
        onEntryClick: (WorkKey) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                LibraryContent(state = state, onEvent = onEvent, onEntryClick = onEntryClick, onImportClick = {})
            }
        }
    }
}
