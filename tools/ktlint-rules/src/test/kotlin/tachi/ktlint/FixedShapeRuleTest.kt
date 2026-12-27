package tachi.ktlint

import io.github.ktlint.core.test.KtLintAssertThat.Companion.assertThatRule
import io.github.ktlint.core.test.LintViolation
import org.junit.jupiter.api.Test

class FixedShapeRuleTest {
    private val fixedShape = assertThatRule { FixedShapeRule() }

    @Test
    fun `a corner of a fixed size is refused, written out or by its name`() {
        fixedShape(
            """
            private val CardCorner = 12.dp

            fun card() {
                Modifier.clip(RoundedCornerShape(CardCorner))
                Modifier.clip(RoundedCornerShape(topStart = 8.dp, topEnd = 0.dp))
            }
            """.trimIndent(),
        ).hasLintViolationsWithoutAutoCorrect(
            LintViolation(4, 38, corner("CardCorner")),
            LintViolation(5, 49, corner("8.dp")),
        )
    }

    @Test
    fun `the cover of a row with a size of its own is refused`() {
        fixedShape(
            """
            private val ListCoverSize = 44.dp

            fun row() {
                CoverImage(model = url, modifier = Modifier.size(56.dp).clip(shape))
            }
            """.trimIndent(),
        ).hasLintViolationsWithoutAutoCorrect(
            LintViolation(1, 29, cover("44.dp")),
            LintViolation(4, 54, cover("56.dp")),
        )
    }

    @Test
    fun `the theme's shapes and tokens, a drawing and a large cover are fine`() {
        fixedShape(
            """
            private val CoverWidth = 120.dp
            private val CoverGap = 12.dp
            private val BoxCorner = 2.dp
            private val PanelCorner = 28.dp

            fun row() {
                CoverImage(model = url, modifier = Modifier.size(TachiTokens.SmallCover), shape = shapes.small)
                RoundedCornerShape(BoxCorner)
                RoundedCornerShape(PanelCorner * corners.scale)
                RoundedCornerShape(percent = 50)
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `a preview, a test, a widget and the shared components may use them`() {
        fixedShape(
            """
            @Preview
            @Composable
            private fun CardPreview() {
                Box(modifier = Modifier.clip(RoundedCornerShape(16.dp)))
            }
            """.trimIndent(),
        ).hasNoLintViolations()

        val exempt =
            listOf(
                "import org.junit.Test",
                "import androidx.glance.GlanceModifier",
                "package eu.kanade.tachiyomi.core.ui.components",
            )

        for (header in exempt) {
            fixedShape(
                """
                $header

                val shape = RoundedCornerShape(16.dp)
                """.trimIndent(),
            ).hasNoLintViolations()
        }
    }

    private fun corner(size: String) = "Use 'MaterialTheme.shapes' in place of '$size'"

    private fun cover(size: String) = "Use 'TachiTokens.SmallCover' or 'LargeCover' in place of '$size'"
}
