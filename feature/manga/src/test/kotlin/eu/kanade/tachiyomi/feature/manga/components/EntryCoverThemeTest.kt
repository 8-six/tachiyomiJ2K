package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntryCoverThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a color read while the page shows changes the scheme once`() {
        var accent by mutableStateOf<Int?>(null)
        val schemes = mutableListOf<Color>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryCoverTheme(accent = accent) {
                    val primary = MaterialTheme.colorScheme.primary

                    SideEffect { if (schemes.lastOrNull() != primary) schemes += primary }
                }
            }
        }

        composeRule.runOnIdle { accent = ACCENT }
        composeRule.waitForIdle()

        assertEquals("$schemes", 2, schemes.size)
    }

    private companion object {
        const val ACCENT = 0xFFB3261E.toInt()
    }
}
