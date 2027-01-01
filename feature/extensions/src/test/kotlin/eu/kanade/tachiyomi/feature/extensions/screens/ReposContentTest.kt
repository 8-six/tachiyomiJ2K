package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.components.REPO_ADD_TAG
import eu.kanade.tachiyomi.feature.extensions.overlays.REPO_DELETE_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.extensions.overlays.REPO_SAVE_TAG
import eu.kanade.tachiyomi.feature.extensions.overlays.REPO_URL_FIELD_TAG
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.RepoInfo
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.TestRepos
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val NOTHING = ExtensionsUiState(isLoading = false)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ReposContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<ReposEvent>()

    @Test
    fun `each repository has its name and the last read`() {
        show(REPOS_STATE)

        composeRule.onNodeWithText("Keiyoushi").assertIsDisplayed()
        composeRule.onNodeWithText("1214 extensions").assertIsDisplayed()
        composeRule.onNodeWithText("Did not answer the last time").assertIsDisplayed()
        composeRule.onNodeWithText("Disabled").assertIsDisplayed()
        composeRule.onNodeWithText("212 plugins").assertIsDisplayed()
    }

    @Test
    fun `add, a row and its menu send their events`() {
        show(REPOS_STATE)

        composeRule.onNodeWithTag(REPO_ADD_TAG).performClick()
        composeRule.onNodeWithText("Keiyoushi").performClick()
        pick(repo = TestRepos.disabled, entry = "Enable")
        pick(repo = TestRepos.keiyoushi, entry = "Edit")
        pick(repo = TestRepos.keiyoushi, entry = "Remove")

        assertEquals(
            listOf(
                ReposEvent.AddClicked(),
                ReposEvent.EditClicked(TestRepos.keiyoushi),
                ReposEvent.EnabledToggled(TestRepos.disabled),
                ReposEvent.EditClicked(TestRepos.keiyoushi),
                ReposEvent.RemoveClicked(TestRepos.keiyoushi),
            ),
            events,
        )
    }

    @Test
    fun `a plugin repository has no switch, and only one with a Discord offers it`() {
        show(REPOS_STATE)

        composeRule.onNodeWithContentDescription("Options of ${TestRepos.plugins.title}").performClick()
        composeRule.onNodeWithText("Open website").assertIsDisplayed()
        composeRule.onNodeWithText("Disable").assertDoesNotExist()
        composeRule.onNodeWithText("Open Discord").assertDoesNotExist()
    }

    @Test
    fun `a new repository says what it lists, and an edited one cannot change it`() {
        var state by mutableStateOf(REPOS_ADD_STATE)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ExtensionsContent(state = NOTHING, repos = state, onEvent = {}, onRepoEvent = { events += it })
            }
        }

        composeRule.onNodeWithText("Index of Tachiyomi extensions", substring = true).assertIsDisplayed()
        composeRule.onNode(hasText("Novel") and hasAnyAncestor(isDialog())).performClick()
        assertEquals(listOf<ReposEvent>(ReposEvent.KindPicked(RepoKind.PLUGIN)), events)

        state = REPOS_EDITOR_STATE
        composeRule.onNode(hasText("Novel") and hasAnyAncestor(isDialog())).assertDoesNotExist()
    }

    @Test
    fun `the dialog shows the error under the field and sends edits and save`() {
        show(REPOS_EDITOR_STATE)

        composeRule.onNodeWithText("Could not reach or parse this repository").assertIsDisplayed()
        composeRule.onNodeWithTag(REPO_URL_FIELD_TAG).performTextReplacement("https://example.org")
        composeRule.onNodeWithTag(REPO_SAVE_TAG).performClick()

        assertEquals(
            listOf(
                ReposEvent.TextChanged("https://example.org"),
                ReposEvent.EditSaved,
            ),
            events,
        )
    }

    @Test
    fun `the delete confirmation names the repository`() {
        show(REPOS_STATE.copy(removing = TestRepos.keiyoushi))

        composeRule.onNodeWithText("Do you wish to remove the repository \"Keiyoushi\"?").assertIsDisplayed()
        composeRule.onNodeWithTag(REPO_DELETE_CONFIRM_TAG).performClick()

        assertEquals(listOf(ReposEvent.RemoveConfirmed), events)
    }

    @Test
    fun `a list that failed to load offers a retry`() {
        show(ReposUiState(isLoading = false, isFailed = true))

        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf(ReposEvent.Retried), events)
    }

    @Test
    fun `a search looks for extensions alone`() {
        show(REPOS_STATE, NOTHING.copy(query = "a"))

        composeRule.onNodeWithText("Keiyoushi").assertDoesNotExist()
        composeRule.onNodeWithText("No extensions found").assertIsDisplayed()
    }

    @Test
    fun `with no repository at all the page offers to add one`() {
        show(ReposUiState(isLoading = false))

        composeRule.onNodeWithText("No repositories yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add repository").performClick()

        assertEquals(listOf<ReposEvent>(ReposEvent.AddClicked()), events)
    }

    private fun pick(
        repo: RepoInfo,
        entry: String,
    ) {
        composeRule.onNodeWithContentDescription("Options of ${repo.title}").performClick()
        composeRule.onNodeWithText(entry).performClick()
    }

    private fun show(
        state: ReposUiState,
        extensions: ExtensionsUiState = NOTHING,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                ExtensionsContent(state = extensions, repos = state, onEvent = {}, onRepoEvent = { events += it })
            }
        }
    }
}
