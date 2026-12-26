package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import eu.kanade.tachiyomi.core.data.LibraryOverview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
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
    fun `the last row of totals is as high as the others and fills the width`() {
        val state = StatsUiState(isLoading = false, overview = LibraryOverview(works = 3, sources = 1))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StatsContent(state = state, onRetry = {}, onOpenDetails = {}, onBack = {})
            }
        }

        val first = composeRule.onNodeWithText("Titles in library").getUnclippedBoundsInRoot()
        val third = composeRule.onNodeWithText("Read chapters").getUnclippedBoundsInRoot()
        val last = composeRule.onNodeWithText("Read duration").getUnclippedBoundsInRoot()

        assertEquals(third.right.value, last.right.value, 1f)
        assertEquals(first.height.value, last.height.value, 1f)
    }

    @Test
    fun `the gap between totals follows the compact density`() {
        val state = StatsUiState(isLoading = false, overview = LibraryOverview(works = 3, sources = 1))

        composeRule.setContent {
            TachiTheme(density = ThemeDensity.COMPACT, dynamicColor = false) {
                StatsContent(state = state, onRetry = {}, onOpenDetails = {}, onBack = {})
            }
        }

        val first = composeRule.onNodeWithText("Titles in library").getUnclippedBoundsInRoot()
        val second = composeRule.onNodeWithText("Total chapters").getUnclippedBoundsInRoot()
        val expected = TachiSpacing.forDensity(ThemeDensity.COMPACT).scaled(8.dp).value

        assertEquals(expected, (second.left - first.right).value, 1f)
    }
}
