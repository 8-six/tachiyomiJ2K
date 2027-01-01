package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.state.EntryCategoryPick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntryDialogRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `unticking every category survives the activity being recreated`() {
        var picked: Set<String>? = null
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent {
            TachiTheme(dynamicColor = false) {
                EntryCategorySheet(
                    pick = EntryCategoryPick(names = listOf("Reading"), selected = setOf("Reading")),
                    onPick = { picked = it },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Reading").performClick()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitForIdle()

        assertEquals(emptySet<String>(), picked)
    }
}
