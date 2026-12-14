package app.cash.quickjs

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class QuickJsCompatTest {
    interface Calculator {
        fun add(
            a: Int,
            b: Int,
        ): Int

        fun greet(name: String): String
    }

    interface JsApi {
        fun twice(value: Int): Int

        fun upper(text: String): String
    }

    @Test
    fun `numbers strings booleans and null come back like before`() {
        QuickJs.create().use { js ->
            assertEquals(3, js.evaluate("1 + 2"))
            assertTrue(js.evaluate("1 + 2") is Int)
            assertEquals(1.5, js.evaluate("3 / 2"))
            assertEquals("ab", js.evaluate("'a' + 'b'"))
            assertEquals(true, js.evaluate("1 < 2"))
            assertNull(js.evaluate("undefined"))
            assertNull(js.evaluate("null"))
            assertEquals(4_294_967_296.0, js.evaluate("2 ** 32"))
        }
    }

    @Test
    fun `state survives between evaluations`() {
        QuickJs.create().use { js ->
            js.evaluate("var counter = 41")
            assertEquals(42, js.evaluate("++counter"))
        }
    }

    @Test
    fun `script errors throw QuickJsException with the message`() {
        QuickJs.create().use { js ->
            val error =
                assertThrows<QuickJsException> {
                    js.evaluate(script = "throw new Error('boom')", fileName = "test.js")
                }

            assertTrue(error.message.orEmpty().contains("boom"))
        }
    }

    @Test
    fun `compiled bytecode runs`() {
        QuickJs.create().use { js ->
            val bytecode = js.compile(sourceCode = "6 * 7", fileName = "answer.js")

            assertEquals(42, js.execute(bytecode))
        }
    }

    @Test
    fun `java interface objects can be called from javascript`() {
        QuickJs.create().use { js ->
            js.set(
                "calc",
                Calculator::class.java,
                object : Calculator {
                    override fun add(
                        a: Int,
                        b: Int,
                    ) = a + b

                    override fun greet(name: String) = "hi $name"
                },
            )
            assertEquals(5, js.evaluate("calc.add(2, 3)"))
            assertEquals("hi ana", js.evaluate("calc.greet('ana')"))
        }
    }

    @Test
    fun `javascript objects can be called from java`() {
        QuickJs.create().use { js ->
            js
                .evaluate(
                    "var api = { twice: function (v) { return v * 2 }, " +
                        "upper: function (t) { return t.toUpperCase() } }",
                )
            val api = js.get("api", JsApi::class.java)

            assertEquals(42, api.twice(21))
            assertEquals("QUOTE \"X\"", api.upper("quote \"x\""))
        }
    }

    @Test
    fun `promises settle within one evaluation`() {
        QuickJs.create().use { js ->
            js.evaluate("var out = 0; Promise.resolve(5).then(function (v) { out = v })")
            assertEquals(5, js.evaluate("out"))
        }
    }

    @Test
    @Suppress("StringShouldBeRawString") // The test checks escaping of real control characters.
    fun `string literals survive any character`() {
        QuickJs.create().use { js ->
            val text = "a\"b\\c\nd\te\u2028f\u0001g ção 日本"

            assertEquals(text, js.evaluate(QuickJs.quote(text)))
        }
    }

    @Test
    @Suppress("MissingUseCall") // The test closes the instance explicitly twice.
    fun `close is idempotent`() {
        val js = QuickJs.create()

        js.close()
        js.close()
    }
}
