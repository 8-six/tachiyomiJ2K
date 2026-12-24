package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntryRevealStageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a list that comes back unscrolled has its rows in the first frame`() {
        val stages = mutableListOf<Int>()
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent {
            stages += rememberRevealStage(listState = rememberLazyListState(), isLoading = false)
        }

        composeRule.waitForIdle()

        assertEquals("the first opening is staged", listOf(0, REVEAL_ROWS, REVEAL_ALL), stages.distinct())

        stages.clear()
        restoration.emulateSavedInstanceStateRestore()

        assertEquals(REVEAL_ALL, stages.first())
    }
}
