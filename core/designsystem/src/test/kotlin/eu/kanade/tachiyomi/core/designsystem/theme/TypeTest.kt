package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TypeTest {
    @Test
    fun `the chosen font reaches every style, the emphasized ones too`() {
        for (font in ThemeFont.entries - ThemeFont.SYSTEM) {
            val styles = tachiTypography(font).styles()

            assertEquals(30, styles.size)
            assertEquals(setOf<FontFamily?>(font.family()), styles.map(TextStyle::fontFamily).toSet())
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private fun Typography.styles() =
        listOf(
            displayLarge,
            displayMedium,
            displaySmall,
            headlineLarge,
            headlineMedium,
            headlineSmall,
            titleLarge,
            titleMedium,
            titleSmall,
            bodyLarge,
            bodyMedium,
            bodySmall,
            labelLarge,
            labelMedium,
            labelSmall,
            displayLargeEmphasized,
            displayMediumEmphasized,
            displaySmallEmphasized,
            headlineLargeEmphasized,
            headlineMediumEmphasized,
            headlineSmallEmphasized,
            titleLargeEmphasized,
            titleMediumEmphasized,
            titleSmallEmphasized,
            bodyLargeEmphasized,
            bodyMediumEmphasized,
            bodySmallEmphasized,
            labelLargeEmphasized,
            labelMediumEmphasized,
            labelSmallEmphasized,
        )
}
