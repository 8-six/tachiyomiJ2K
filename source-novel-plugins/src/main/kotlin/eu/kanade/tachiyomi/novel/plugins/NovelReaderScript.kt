package eu.kanade.tachiyomi.novel.plugins

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.QuickJsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import java.util.concurrent.Executors

/** A fresh context with Cheerio and no native host bindings. */
class NovelReaderScript(
    private val bytecode: NovelBytecodeCache,
) {
    suspend fun transform(
        html: String,
        script: String,
    ): String {
        require(html.length <= MAX_HTML_LENGTH) { "HTML is ${html.length} chars, limit $MAX_HTML_LENGTH" }
        require(script.length <= MAX_SCRIPT_CHARS) { "Script is ${script.length} chars, limit $MAX_SCRIPT_CHARS" }

        return slots.withPermit {
            val executor =
                Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "NovelReaderScript").apply { isDaemon = true }
                }

            executor.asCoroutineDispatcher().use { dispatcher ->
                withContext(dispatcher) {
                    QuickJs.create(dispatcher).use { js ->
                        js.memoryLimit = READER_MEMORY_LIMIT_BYTES
                        js.maxStackSize = READER_STACK_LIMIT_BYTES
                        js.evaluationTimeoutMillis = RUNTIME_LOAD_TIMEOUT_MILLIS
                        js.evaluate<Any?>(bytecode.runtime(js))
                        js.evaluate<Any?>(bootstrap(html))
                        js.evaluationTimeoutMillis = SCRIPT_TIMEOUT_MILLIS
                        val output = js.evaluate<String>(scriptSource(script))

                        require(output.length <= MAX_HTML_LENGTH) {
                            "Chapter output is ${output.length} chars, limit $MAX_HTML_LENGTH"
                        }

                        output
                    }
                }
            }
        }
    }

    /**
     * Like [transform], but a script failure or an oversized page returns [html] unchanged: reader scripts are
     * optional improvements and must never stop the reader from showing the original chapter.
     */
    suspend fun transformOrOriginal(
        html: String,
        script: String,
    ): String =
        try {
            transform(html, script)
        } catch (e: CancellationException) {
            throw e
        } catch (_: QuickJsException) {
            html
        } catch (_: IllegalArgumentException) {
            html
        }

    // Ktlint's official style and detekt disagree on trimmed raw string indentation; ktlint formats it.
    @Suppress("MultilineRawStringIndentation")
    private fun bootstrap(html: String): String =
        """
        __lnr.load((require, module) => {
            const load = require('cheerio').load;
            globalThis.$ = load(${JsonPrimitive(html)});
            module.exports.default = {id: 'chapter'};
        });
        delete globalThis.__lnr;
        """.trimIndent()

    @Suppress("MultilineRawStringIndentation")
    private fun scriptSource(script: String): String =
        """
        (() => {
            const $ = globalThis.$;
            const serialize = $.html.bind($);
            (function ($) {
                $script
            })($);
            const output = serialize();
            if (output.length > $MAX_HTML_LENGTH) throw new Error('Chapter output too large');
            return output;
        })()
        """.trimIndent()

    private companion object {
        const val MAX_HTML_LENGTH = 1_000_000
        const val MAX_SCRIPT_CHARS = 256 shl 10
        const val READER_MEMORY_LIMIT_BYTES = 32L * 1024 * 1024
        const val READER_STACK_LIMIT_BYTES = 512L * 1024
        const val RUNTIME_LOAD_TIMEOUT_MILLIS = 1_000L
        const val SCRIPT_TIMEOUT_MILLIS = 200L
        val slots = Semaphore(2)
    }
}
