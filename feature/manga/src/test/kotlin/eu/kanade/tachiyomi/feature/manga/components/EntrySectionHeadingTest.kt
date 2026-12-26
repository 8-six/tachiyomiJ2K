package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class EntrySectionHeadingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the filter summary dims at standard contrast and turns readable in high contrast`() {
        var standard = Color.Unspecified
        var high = Color.Unspecified
        var onSurface = Color.Unspecified
        var surface = Color.Unspecified

        composeRule.setContent {
            Column {
                TachiTheme(darkTheme = false, dynamicColor = false) {
                    standard = filterSummaryColor()
                }

                TachiTheme(darkTheme = false, dynamicColor = false, contrast = ThemeContrast.HIGH) {
                    high = filterSummaryColor()
                    onSurface = MaterialTheme.colorScheme.onSurface
                    surface = MaterialTheme.colorScheme.surface
                }
            }
        }

        assertEquals(0.38f, standard.alpha, ALPHA_TOLERANCE)
        assertEquals(onSurface, high)
        assertEquals(1f, high.alpha, ALPHA_TOLERANCE)
        assertTrue(contrastRatio(first = high, second = surface) >= MINIMUM_CONTRAST)
    }

    private companion object {
        const val ALPHA_TOLERANCE = 0.001f
        const val MINIMUM_CONTRAST = 4.5f
    }
}
