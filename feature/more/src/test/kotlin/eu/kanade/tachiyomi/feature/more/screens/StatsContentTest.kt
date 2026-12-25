package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import eu.kanade.tachiyomi.core.data.LibraryOverview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.more.state.StatsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h1200dp-xhdpi")
class StatsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the last row of totals has tiles of the same size as the others`() {
        val state = StatsUiState(isLoading = false, overview = LibraryOverview(works = 3, sources = 1))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StatsContent(state = state, onRetry = {}, onOpenDetails = {}, onBack = {})
            }
        }

        val first = composeRule.onNodeWithText("Titles in library").getUnclippedBoundsInRoot()
        val last = composeRule.onNodeWithText("Read duration").getUnclippedBoundsInRoot()

        assertEquals(first.width.value, last.width.value, 1f)
        assertEquals(first.height.value, last.height.value, 1f)
    }
}
