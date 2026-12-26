package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.DpRect
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.components.REPO_ADD_TAG
import eu.kanade.tachiyomi.feature.extensions.overlays.REPO_DELETE_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.extensions.overlays.REPO_DELETE_TAG
import eu.kanade.tachiyomi.feature.extensions.overlays.REPO_SAVE_TAG
import eu.kanade.tachiyomi.feature.extensions.overlays.REPO_URL_FIELD_TAG
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.TestRepos
import org.junit.Assert.assertEquals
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
class ReposContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<ReposEvent>()

    @Test
    fun `the help under the stores names the app Tachi`() {
        show(REPOS_STATE)

        composeRule.onNodeWithText("Add more stores to Tachi.", substring = true).assertExists()
    }

    @Test
    fun `rows show the name, the URL and the last read`() {
        show(REPOS_STATE)

        composeRule.onNodeWithText("Keiyoushi").assertIsDisplayed()
        composeRule.onNodeWithText(TestRepos.keiyoushi.url.removePrefix("https://")).assertIsDisplayed()
        composeRule.onNodeWithText("1214 extensions").assertIsDisplayed()
        composeRule.onNodeWithText("Could not be read the last time").assertIsDisplayed()
        composeRule.onNodeWithText("Disabled").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Discord of Keiyoushi").assertIsDisplayed()
    }

    @Test
    fun `add, a row, its switch and the plugin tab send their events`() {
        show(REPOS_STATE)

        composeRule.onNodeWithTag(REPO_ADD_TAG).performClick()
        composeRule.onNodeWithText("Keiyoushi").performClick()
        composeRule.onNodeWithContentDescription("Enable repo").performClick()
        composeRule.onNodeWithText("LNReader plugins").performClick()

        assertEquals(
            listOf(
                ReposEvent.AddClicked(),
                ReposEvent.EditClicked(TestRepos.keiyoushi),
                ReposEvent.EnabledToggled(TestRepos.disabled),
                ReposEvent.KindPicked(RepoKind.PLUGIN),
            ),
            events,
        )
    }

    @Test
    fun `the plugin tab offers no switch and says when it is empty`() {
        show(PLUGINS_EMPTY_STATE)

        composeRule.onNodeWithText("No plugin repositories yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add repository").assertIsDisplayed()
    }

    @Test
    fun `the dialog shows the error under the field and sends edits, save and delete`() {
        show(REPOS_EDITOR_STATE)

        composeRule.onNodeWithText("Could not reach or parse this store").assertIsDisplayed()
        composeRule.onNodeWithTag(REPO_URL_FIELD_TAG).performTextReplacement("https://example.org")
        composeRule.onNodeWithTag(REPO_SAVE_TAG).performClick()
        composeRule.onNodeWithTag(REPO_DELETE_TAG).performClick()

        assertEquals(
            listOf(
                ReposEvent.TextChanged("https://example.org"),
                ReposEvent.EditSaved,
                ReposEvent.RemoveClicked,
            ),
            events,
        )
    }

    @Test
    fun `the edit dialog keeps the Material spacing between its actions`() {
        show(REPOS_EDITOR_STATE)

        val delete = composeRule.onNodeWithTag(REPO_DELETE_TAG).getUnclippedBoundsInRoot()
        val cancel = composeRule.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        val save = composeRule.onNodeWithTag(REPO_SAVE_TAG).getUnclippedBoundsInRoot()

        assertApart(first = delete, second = cancel)
        assertApart(first = cancel, second = save)
        assertApart(first = delete, second = save)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `the edit dialog actions stay apart in a narrow dialog at large font`() {
        show(REPOS_EDITOR_STATE)

        val delete = composeRule.onNodeWithTag(REPO_DELETE_TAG).getUnclippedBoundsInRoot()
        val cancel = composeRule.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        val save = composeRule.onNodeWithTag(REPO_SAVE_TAG).getUnclippedBoundsInRoot()

        assertApart(first = delete, second = cancel)
        assertApart(first = cancel, second = save)
        assertApart(first = delete, second = save)
    }

    @Test
    fun `the delete confirmation names the store`() {
        show(REPOS_STATE.copy(removing = TestRepos.keiyoushi))

        composeRule.onNodeWithText("Do you wish to delete the store \"Keiyoushi\"?").assertIsDisplayed()
        composeRule.onNodeWithTag(REPO_DELETE_CONFIRM_TAG).performClick()

        assertEquals(listOf(ReposEvent.RemoveConfirmed), events)
    }

    @Test
    fun `a list that failed to load offers a retry`() {
        show(ReposUiState(isLoading = false, isFailed = true))

        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf(ReposEvent.Retried), events)
    }

    private fun show(state: ReposUiState) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                ReposContent(state = state, onEvent = { events += it }, onBack = {})
            }
        }
    }

    private fun assertApart(
        first: DpRect,
        second: DpRect,
    ) {
        val horizontalGap = maxOf(a = first.left - second.right, b = second.left - first.right)
        val verticalGap = maxOf(a = first.top - second.bottom, b = second.top - first.bottom)

        assertTrue(
            "The actions touch: $first and $second",
            horizontalGap.value > 4f || verticalGap.value > 4f,
        )
    }
}
