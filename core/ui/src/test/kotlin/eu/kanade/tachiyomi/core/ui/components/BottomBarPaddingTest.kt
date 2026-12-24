package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val RESTING = "resting"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class BottomBarPaddingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `what rests on a hidden bar stays above the system's navigation`() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalBottomBarPadding provides 128.dp,
                LocalBottomBarHidden provides { 1f },
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        modifier =
                            Modifier
                                .bottomBarPadding(system = WindowInsets(bottom = 48.dp))
                                .size(40.dp)
                                .testTag(RESTING),
                    )
                }
            }
        }

        val bounds = composeRule.onNodeWithTag(RESTING).getBoundsInRoot()

        assertEquals(800f - 48f, bounds.bottom.value, 0.5f)
    }
}
