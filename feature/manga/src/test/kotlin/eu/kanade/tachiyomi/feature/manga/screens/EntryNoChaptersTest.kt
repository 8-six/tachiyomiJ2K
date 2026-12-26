package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val ONLINE = "No chapters."
private const val LOCAL = "No chapters. For a local entry, add chapter files to its folder."

@RunWith(RobolectricTestRunner::class)
class EntryNoChaptersTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a series of an online source only says it has no chapters`() {
        show(isLocal = false)

        composeRule.onNodeWithText(ONLINE).assertExists()
        composeRule.onNodeWithText(LOCAL).assertDoesNotExist()
    }

    @Test
    fun `a local series says where its chapter files go`() {
        show(isLocal = true)

        composeRule.onNodeWithText(LOCAL).assertExists()
    }

    @Test
    fun `the empty state keeps the chapter list and count header`() {
        show(isLocal = false)

        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).assertExists()
        composeRule.onNodeWithText("0 chapters").assertExists()
    }

    private fun show(isLocal: Boolean) {
        val state = headerState().let { it.copy(chapters = emptyList(), header = it.header.copy(isLocal = isLocal)) }

        composeRule.setContent { EntryWithCover(state = state) }
        composeRule.waitForIdle()
    }
}
