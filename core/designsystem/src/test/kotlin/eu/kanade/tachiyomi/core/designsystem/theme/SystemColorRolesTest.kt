package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SystemColorRolesTest {
    // What One UI 8 answers for the system roles of an Android 16 phone.
    private val samsungDark =
        darkColorScheme(
            primary = Color(0xFF387AFF),
            onPrimary = Color(0xFFFCFCFF),
            background = Color(0xFF010102),
            surface = Color(0xFF17171A),
            surfaceContainer = Color(0xFF3A3A3D),
            surfaceContainerHigh = Color(0xFF4D4D52),
            surfaceContainerHighest = Color(0xFF23262E),
            outlineVariant = Color(0xFF4D4D52),
            onSurface = Color(0xFFFCFCFF),
            onSurfaceVariant = Color(0xFFFCFCFF),
        )
    private val samsungLight =
        lightColorScheme(
            primary = Color(0xFF387AFF),
            onPrimary = Color(0xFFFCFCFF),
            background = Color(0xFFF1F1F3),
            surface = Color(0xFFFCFCFF),
            surfaceContainerHigh = Color(0xFFCCCCCE),
            surfaceContainerHighest = Color(0xFFE1E2ED),
            outlineVariant = Color(0xFFCCCCCE),
            onSurface = Color(0xFF010102),
            onSurfaceVariant = Color(0xFF010102),
        )

    @Test
    fun `One UI gets a quieter secondary text and a bar in the color of its page`() {
        listOf(samsungDark, samsungLight).forEach { scheme ->
            val fixed = scheme.withDistinctRoles(quietText = Color.Gray)

            assertEquals(Color.Gray, fixed.onSurfaceVariant)
            assertEquals(scheme.background, fixed.surface)
        }
    }

    @Test
    fun `the highest container of One UI stands further from the page than the high one`() {
        val dark = samsungDark.withDistinctRoles(quietText = Color.Gray)
        val light = samsungLight.withDistinctRoles(quietText = Color.Gray)

        assertTrue(dark.surfaceContainerHighest.luminance() > dark.surfaceContainerHigh.luminance())
        assertTrue(light.surfaceContainerHighest.luminance() < light.surfaceContainerHigh.luminance())
    }

    @Test
    fun `a thin line of One UI shows on a dialog`() {
        listOf(samsungDark, samsungLight).forEach { scheme ->
            val fixed = scheme.withDistinctRoles(quietText = Color.Gray)

            assertTrue(contrastRatio(first = fixed.outlineVariant, second = fixed.surfaceContainerHigh) >= 1.25f)
        }
    }

    @Test
    fun `the accent of One UI is read on a card, and its own text on the accent`() {
        listOf(samsungDark, samsungLight).forEach { scheme ->
            val fixed = scheme.withDistinctRoles(quietText = Color.Gray)

            assertTrue(contrastRatio(first = scheme.primary, second = scheme.surfaceContainerHigh) < 4.5f)
            assertTrue(contrastRatio(first = fixed.primary, second = fixed.surfaceContainerHigh) >= 4.5f)
            assertTrue(contrastRatio(first = fixed.onPrimary, second = fixed.primary) >= 4.5f)
        }
    }

    @Test
    fun `a system palette with its roles in order stays as it is`() {
        listOf(darkColorScheme(), lightColorScheme()).forEach { scheme ->
            assertEquals(scheme.roles(), scheme.withDistinctRoles(quietText = Color.Gray).roles())
        }
    }

    private fun ColorScheme.roles(): List<Color> =
        listOf(
            primary,
            onPrimary,
            background,
            surface,
            onSurface,
            onSurfaceVariant,
            surfaceContainerHigh,
            surfaceContainerHighest,
            outlineVariant,
        )
}
