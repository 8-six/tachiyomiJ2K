package tachi.ktlint

import io.github.ktlint.core.test.KtLintAssertThat.Companion.assertThatRule
import io.github.ktlint.core.test.LintViolation
import org.junit.jupiter.api.Test

class FixedGapRuleTest {
    private val fixedGap = assertThatRule { FixedGapRule() }

    @Test
    fun `a gap of a fixed size is refused, written out or by its name`() {
        fixedGap(
            """
            private val RowGap = 16.dp

            fun row() {
                Modifier.padding(horizontal = 8.dp, vertical = if (isFirst) 0.dp else RowGap)
                Arrangement.spacedBy(RowGap)
                Modifier.padding(start + PaddingValues(12.dp))
            }
            """.trimIndent(),
        ).hasLintViolationsWithoutAutoCorrect(
            LintViolation(4, 35, message("8.dp")),
            LintViolation(4, 75, message("RowGap")),
            LintViolation(5, 26, message("RowGap")),
            LintViolation(6, 44, message("12.dp")),
        )
    }

    @Test
    fun `a gap that follows the density, a line and a fixed room are fine`() {
        fixedGap(
            """
            private val RowGap = 16.dp
            private val BarRoom = 88.dp

            fun row() {
                Modifier.padding(horizontal = scaled(8.dp), vertical = LocalTachiSpacing.current.scaled(RowGap))
                Modifier.padding(horizontal = 2.dp, vertical = BarRoom).size(16.dp)
                Arrangement.spacedBy(spacing.small)
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `a preview, a test and a widget may use them`() {
        fixedGap(
            """
            @Preview
            @Composable
            private fun RowPreview() {
                Row(modifier = Modifier.padding(16.dp))
            }
            """.trimIndent(),
        ).hasNoLintViolations()

        for (exempt in listOf("org.junit.Test", "androidx.glance.GlanceModifier")) {
            fixedGap(
                """
                import $exempt

                fun row() = GlanceModifier.padding(8.dp)
                """.trimIndent(),
            ).hasNoLintViolations()
        }
    }

    private fun message(gap: String) = "Use 'scaled($gap)', so the gap follows the app's density"
}
