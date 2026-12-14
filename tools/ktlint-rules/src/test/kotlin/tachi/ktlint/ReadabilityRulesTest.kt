package tachi.ktlint

import io.github.ktlint.core.test.KtLintAssertThat.Companion.assertThatRule
import io.github.ktlint.core.test.LintViolation
import org.junit.jupiter.api.Test

class ReadabilityRulesTest {
    private val beforeStatement = assertThatRule { BlankLineBeforeStatementRule() }
    private val afterBlock = assertThatRule { BlankLineAfterBlockRule() }
    private val afterDeclarations = assertThatRule { BlankLineAfterDeclarationsRule() }
    private val memberOrder = assertThatRule { ClassMemberOrderRule() }
    private val overloads = assertThatRule { OverloadsAdjacentRule() }

    @Test
    fun `adds a blank line before a control statement that follows another statement`() {
        beforeStatement(
            """
            fun f(a: Int): Int {
                println(a)
                if (a > 0) {
                    println(a)
                }

                println(a)
                return a
            }
            """.trimIndent(),
        ).hasLintViolations(
            LintViolation(3, 5, "Expected a blank line before this statement"),
            LintViolation(8, 5, "Expected a blank line before this statement"),
        ).isFormattedAs(
            """
            fun f(a: Int): Int {
                println(a)

                if (a > 0) {
                    println(a)
                }

                println(a)

                return a
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `accepts a control statement that starts its block`() {
        beforeStatement(
            """
            fun f(a: Int): Int {
                if (a > 0) {
                    return 1
                }

                return a
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `accepts a one-line guard that follows another one-line guard`() {
        beforeStatement(
            """
            fun f(a: Int): Int {
                if (a > 0) return 1
                if (a < 0) return -1

                return a
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `puts the blank line above the comment that belongs to the statement`() {
        beforeStatement(
            """
            fun f(a: Int): Int {
                println(a)
                // explains the check
                if (a > 0) {
                    println(a)
                }

                return a
            }
            """.trimIndent(),
        ).hasLintViolation(3, 5, "Expected a blank line before this statement")
            .isFormattedAs(
                """
                fun f(a: Int): Int {
                    println(a)

                    // explains the check
                    if (a > 0) {
                        println(a)
                    }

                    return a
                }
                """.trimIndent(),
            )
    }

    @Test
    fun `does not report else branches or expression bodies`() {
        beforeStatement(
            """
            fun f(a: Int): Int {
                val b = if (a > 0) 1 else 2

                return if (b > 1) {
                    1
                } else if (b > 0) {
                    2
                } else {
                    3
                }
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `adds a blank line after a multi-line block`() {
        afterBlock(
            """
            fun f(items: List<Int>) {
                items.forEach {
                    println(it)
                }
                println("done")
            }
            """.trimIndent(),
        ).hasLintViolation(4, 6, "Expected a blank line after this block")
            .isFormattedAs(
                """
                fun f(items: List<Int>) {
                    items.forEach {
                        println(it)
                    }

                    println("done")
                }
                """.trimIndent(),
            )
    }

    @Test
    fun `accepts a multi-line block that ends its scope`() {
        afterBlock(
            """
            fun f(items: List<Int>) {
                println("start")

                items.forEach {
                    println(it)
                }
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `adds a blank line between declarations and the code after them`() {
        afterDeclarations(
            """
            fun f(items: List<Int>) {
                val first = items.first()
                val last = items.last()
                println(first + last)
            }
            """.trimIndent(),
        ).hasLintViolation(3, 28, "Expected a blank line between declarations and the code after them")
            .isFormattedAs(
                """
                fun f(items: List<Int>) {
                    val first = items.first()
                    val last = items.last()

                    println(first + last)
                }
                """.trimIndent(),
            )
    }

    @Test
    fun `accepts declarations that end the block`() {
        afterDeclarations(
            """
            fun f(items: List<Int>): Int {
                val first = items.first()
                val last = items.last()

                return first + last
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `reports class members that break the layout order`() {
        memberOrder(
            """
            class A {
                fun run() = Unit

                val name = "a"

                companion object {
                    const val X = 1
                }

                constructor(value: Int)
            }
            """.trimIndent(),
        ).hasLintViolationsWithoutAutoCorrect(
            LintViolation(4, 5, "properties and init blocks must come before functions"),
            LintViolation(10, 5, "secondary constructors must come before the companion object"),
        )
    }

    @Test
    fun `accepts class members in layout order`() {
        memberOrder(
            """
            class A(val id: Int) {
                val name = "a"

                init {
                    println(name)
                }

                constructor() : this(0)

                fun run() = Unit

                class Nested

                companion object {
                    const val X = 1
                }
            }
            """.trimIndent(),
        ).hasNoLintViolations()
    }

    @Test
    fun `reports overloads that are not next to each other`() {
        overloads(
            """
            class A {
                fun load(id: Int) = id

                fun other() = Unit

                fun load(name: String) = name
            }
            """.trimIndent(),
        ).hasLintViolationWithoutAutoCorrect(6, 5, "Overloads of 'load' must be next to each other")
    }

    @Test
    fun `accepts adjacent overloads and extensions on different receivers`() {
        overloads(
            """
            fun load(id: Int) = id

            fun load(name: String) = name

            fun Int.show() = this

            fun String.show() = this
            """.trimIndent(),
        ).hasNoLintViolations()
    }
}
