package eu.kanade.tachiyomi.feature.reader.novel.screens

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_LIST_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.family
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.R as AndroidR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class NovelReaderLooksTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `nunito has its regular and bold weights set`() {
        val fonts = (NovelFont.NUNITO.family() as FontListFontFamily).fonts

        assertTrue(fonts.map { font -> font.weight }.containsAll(listOf(FontWeight.Normal, FontWeight.Bold)))
    }

    @Test
    fun `hiding the system bars leaves the text where it was`() {
        val state =
            NovelReaderUiState(
                isLoading = false,
                title = "Book",
                chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = "Some text.")),
                currentChapterPath = "/c1",
            )

        composeRule.setContent {
            TachiTheme(dynamicColor = false) { NovelReaderContent(state = state, onEvent = {}, onBack = {}) }
        }

        dispatchStatusBar(isShown = true)
        val shown = composeRule.onNodeWithTag(NOVEL_READER_LIST_TAG).getUnclippedBoundsInRoot().top

        dispatchStatusBar(isShown = false)

        assertEquals(shown, composeRule.onNodeWithTag(NOVEL_READER_LIST_TAG).getUnclippedBoundsInRoot().top)
        assertTrue("$shown", shown.value > 0f)
    }

    private fun dispatchStatusBar(isShown: Boolean) {
        composeRule.runOnUiThread {
            val bar = Insets.of(0, STATUS_BAR_PIXELS, 0, 0)
            val type = WindowInsetsCompat.Type.statusBars()
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(type, if (isShown) bar else Insets.NONE)
                    .setInsetsIgnoringVisibility(type, bar)
                    .setVisible(type, isShown)
                    .build()
            val content = composeRule.activity.findViewById<ViewGroup>(AndroidR.id.content)

            ViewCompat.dispatchApplyWindowInsets(content.getChildAt(0), insets)
        }

        composeRule.waitForIdle()
    }

    private companion object {
        const val STATUS_BAR_PIXELS = 140
    }
}
