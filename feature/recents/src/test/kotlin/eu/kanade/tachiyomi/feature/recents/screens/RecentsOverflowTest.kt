package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_MORE_TAG
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.UpdatesUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val APP_ITEM_TAG = "app_overflow_item"

/** J2K's main overflow (incognito, Settings, Statistics, About, Help) sits on every Recents mode's top bar. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class RecentsOverflowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var clicks = 0

    private val items: @Composable (onDismiss: () -> Unit) -> Unit = { onDismiss ->
        DropdownMenuItem(
            text = { Text("Settings") },
            onClick = {
                onDismiss()
                clicks++
            },
            modifier = Modifier.testTag(APP_ITEM_TAG),
        )
    }

    @Test
    fun `the recents top bar opens the app's overflow and an entry closes it`() {
        show { overflow ->
            RecentsContent(
                state = RecentsUiState(isLoading = false),
                onEvent = {},
                onWorkClick = {},
                onChapterClick = { _, _ -> },
                overflowItems = overflow,
            )
        }

        assertOpensAndCloses()
    }

    @Test
    fun `the history top bar opens the app's overflow and an entry closes it`() {
        show { overflow ->
            HistoryContent(
                state = HistoryUiState(isLoading = false),
                onEvent = {},
                onWorkClick = {},
                onChapterClick = { _, _ -> },
                overflowItems = overflow,
            )
        }

        assertOpensAndCloses()
    }

    @Test
    fun `the updates top bar opens the app's overflow and an entry closes it`() {
        show { overflow ->
            UpdatesContent(
                state = UpdatesUiState(isLoading = false),
                onEvent = {},
                onWorkClick = {},
                onChapterClick = { _, _ -> },
                overflowItems = overflow,
            )
        }

        assertOpensAndCloses()
    }

    @Test
    fun `without the app's items the top bar shows no overflow button`() {
        show {
            RecentsContent(
                state = RecentsUiState(isLoading = false),
                onEvent = {},
                onWorkClick = {},
                onChapterClick = { _, _ -> },
            )
        }

        composeRule.onNodeWithTag(RECENTS_MORE_TAG).assertDoesNotExist()
    }

    private fun assertOpensAndCloses() {
        composeRule.onNodeWithTag(APP_ITEM_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(RECENTS_MORE_TAG).performClick()
        composeRule.onNodeWithTag(APP_ITEM_TAG).performClick()

        assertEquals(1, clicks)
        composeRule.onNodeWithTag(APP_ITEM_TAG).assertDoesNotExist()
    }

    private fun show(content: @Composable (overflow: @Composable (onDismiss: () -> Unit) -> Unit) -> Unit) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                content(items)
            }
        }
    }
}
