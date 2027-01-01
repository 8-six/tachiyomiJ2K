package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiOptionalRowsTest {
    @get:Rule
    val compose = createComposeRule()

    private var name by mutableStateOf<String?>(null)

    @Test
    fun rowsFoldShowingTheLastValue() {
        compose.setContent {
            TachiTheme {
                TachiCardGroups {
                    TachiOptionalRows(value = name) { shown -> Text(text = shown) }
                }
            }
        }

        compose.onNodeWithText("warm.cube").assertDoesNotExist()

        name = "warm.cube"
        compose.onNodeWithText("warm.cube").assertIsDisplayed()

        compose.mainClock.autoAdvance = false
        name = null
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("warm.cube").assertExists()

        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("warm.cube").assertDoesNotExist()
    }
}
