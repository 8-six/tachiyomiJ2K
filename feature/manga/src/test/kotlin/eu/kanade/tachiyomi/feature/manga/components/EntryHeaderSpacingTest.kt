package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.manga.screens.EntryWithCover
import eu.kanade.tachiyomi.feature.manga.screens.fullPage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class EntryHeaderSpacingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the title starts a little under the cover's top with the author right under it`() {
        val page = fullPage()

        composeRule.setContent { EntryWithCover(state = page) }
        composeRule.waitForIdle()

        val cover = composeRule.onNodeWithTag(ENTRY_COVER_TAG).getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithText(page.title, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val author =
            composeRule
                .onNodeWithText(checkNotNull(page.header.author), useUnmergedTree = true)
                .getUnclippedBoundsInRoot()

        assertEquals((cover.top + 8.dp).value, title.top.value, TOLERANCE)
        assertEquals((cover.right + 12.dp).value, title.left.value, TOLERANCE)
        assertEquals(title.bottom.value, author.top.value, TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 0.6f
    }
}
