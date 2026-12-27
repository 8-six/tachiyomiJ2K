package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesFilterRow
import eu.kanade.tachiyomi.domain.browse.SourcesSort
import eu.kanade.tachiyomi.feature.browse.components.SOURCES_FILTER_MORE_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCES_FILTER_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.sourcesFilterSwitchTag
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterEvent
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterUiState
import eu.kanade.tachiyomi.feature.browse.state.SourcesToggleNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SourcesFilterContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val mangaDex = BrowseSource(id = 1L, name = "MangaDex", language = "en")
    private val bato = BrowseSource(id = 2L, name = "Bato", language = "en")

    private val loaded =
        SourcesFilterUiState(
            isLoading = false,
            groups =
                listOf(
                    SourcesFilterGroup(
                        language = "en",
                        isEnabled = true,
                        count = 2,
                        checkedCount = 1,
                        rows =
                            listOf(
                                SourcesFilterRow(source = bato, isChecked = false),
                                SourcesFilterRow(source = mangaDex, isChecked = true),
                            ),
                    ),
                    SourcesFilterGroup(
                        language = "es",
                        isEnabled = false,
                        count = 3,
                        checkedCount = 0,
                        rows = emptyList(),
                    ),
                ),
            openLanguages = setOf("en"),
        )

    @Test
    fun `languages show their switch and open languages their sources`() {
        show(loaded)

        composeRule.onNodeWithTag(sourcesFilterSwitchTag("en")).assertIsOn()
        composeRule.onNodeWithTag(sourcesFilterSwitchTag("es")).assertIsOff()
        composeRule.onNodeWithText("1 of 2 sources").assertIsDisplayed()
        composeRule.onNodeWithText("None of 3").assertIsDisplayed()
        composeRule.onNodeWithText("All sources").assertIsOff()
        composeRule.onNodeWithText("Bato").assertIsOff()
        composeRule.onNodeWithText("MangaDex").assertIsOn()
    }

    @Test
    fun `the switches and checkboxes send their toggles`() {
        val events = mutableListOf<SourcesFilterEvent>()

        show(loaded, onEvent = { events += it })

        composeRule.onNodeWithTag(sourcesFilterSwitchTag("es")).performClick()
        composeRule.onNodeWithText("Spanish").performClick()
        composeRule.onNodeWithText("All sources").performClick()
        composeRule.onNodeWithText("MangaDex").performClick()

        assertEquals(
            listOf(
                SourcesFilterEvent.LanguageToggled(language = "es", isEnabled = true),
                SourcesFilterEvent.LanguageFolded(language = "es", isOpen = true),
                SourcesFilterEvent.LanguageSourcesToggled(language = "en", isChecked = true),
                SourcesFilterEvent.SourceToggled(sourceId = mangaDex.id, isChecked = false),
            ),
            events,
        )
    }

    @Test
    fun `the menu sorts and disables all`() {
        val events = mutableListOf<SourcesFilterEvent>()

        show(loaded, onEvent = { events += it })

        composeRule.onNodeWithTag(SOURCES_FILTER_MORE_TAG).performClick()
        composeRule.onNodeWithText("Enabled").performClick()
        composeRule.onNodeWithTag(SOURCES_FILTER_MORE_TAG).performClick()
        composeRule.onNodeWithText("Disable all").performClick()

        assertEquals(
            listOf(
                SourcesFilterEvent.SortSelected(SourcesSort.ENABLED),
                SourcesFilterEvent.AllToggled(isEnabled = false),
            ),
            events,
        )
    }

    @Test
    fun `a notice shows its count once`() {
        val events = mutableListOf<SourcesFilterEvent>()

        show(loaded.copy(notice = SourcesToggleNotice(isEnabled = false, count = 2)), onEvent = { events += it })
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Disabled 2 sources").assertIsDisplayed()
        assertEquals(listOf(SourcesFilterEvent.NoticeShown), events)
    }

    @Test
    fun `the back button leaves the screen`() {
        var isBack = false

        show(loaded, onBack = { isBack = true })

        composeRule.onNodeWithTag(SOURCES_FILTER_SCREEN_TAG).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertTrue(isBack)
    }

    @Test
    fun `a search shows the matches of closed languages and back closes it`() {
        val events = mutableListOf<SourcesFilterEvent>()
        var isBack = false

        show(
            loaded.copy(isSearchOpen = true, query = "dex", openLanguages = emptySet()),
            onEvent = { events += it },
            onBack = { isBack = true },
        )

        composeRule.onNodeWithText("MangaDex").assertIsDisplayed()
        composeRule.onNodeWithText("All sources").assertDoesNotExist()
        composeRule.onNodeWithTag(SOURCES_FILTER_SEARCH_TAG).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf<SourcesFilterEvent>(SourcesFilterEvent.SearchClosed), events)
        assertFalse(isBack)
    }

    @Test
    fun `no sources shows the empty state`() {
        show(SourcesFilterUiState(isLoading = false))

        composeRule.onNodeWithText("No sources").assertIsDisplayed()
    }

    private fun show(
        state: SourcesFilterUiState,
        onEvent: (SourcesFilterEvent) -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SourcesFilterContent(state = state, onEvent = onEvent, onBack = onBack)
            }
        }
    }
}
