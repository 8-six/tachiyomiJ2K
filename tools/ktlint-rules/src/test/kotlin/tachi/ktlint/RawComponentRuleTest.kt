package tachi.ktlint

import io.github.ktlint.core.test.KtLintAssertThat.Companion.assertThatRule
import io.github.ktlint.core.test.LintViolation
import org.junit.jupiter.api.Test

class RawComponentRuleTest {
    private val rawComponent = assertThatRule { RawComponentRule() }

    @Test
    fun `a screen may not import a component that core ui has`() {
        rawComponent(
            """
            package eu.kanade.tachiyomi.feature.library

            import androidx.compose.material3.DropdownMenu
            import androidx.compose.material3.DropdownMenuItem
            import androidx.compose.material3.ListItem as Row
            """.trimIndent(),
        ).hasLintViolationsWithoutAutoCorrect(
            LintViolation(3, 1, "Use 'TachiDropdownMenu' from core/ui in place of 'DropdownMenu'"),
            LintViolation(4, 1, "Use 'TachiMenuItem' from core/ui in place of 'DropdownMenuItem'"),
            LintViolation(5, 1, "Use 'TachiListItem' from core/ui in place of 'ListItem'"),
        )
    }

    @Test
    fun `core ui builds its components from the raw ones`() {
        rawComponent(
            """
            package eu.kanade.tachiyomi.core.ui.components

            import androidx.compose.material3.DropdownMenu
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `a test may use them`() {
        rawComponent(
            """
            package eu.kanade.tachiyomi.feature.library

            import androidx.compose.material3.DropdownMenu
            import org.junit.Test
            """.trimIndent(),
        ).hasNoLintViolations()
    }
}
