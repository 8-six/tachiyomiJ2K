package eu.kanade.tachiyomi.novel.runtime

import com.dokar.quickjs.QuickJs
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import java.util.concurrent.Executors

/** A fresh context with Cheerio and no native host bindings. */
internal class NovelReaderScript(
    private val bytecode: NovelBytecodeCache,
) {
    suspend fun transform(
        html: String,
        script: String,
    ): String {
        require(html.length <= MAX_HTML_LENGTH)
        return slots.withPermit {
            Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { dispatcher ->
                withContext(dispatcher) {
                    QuickJs.create(dispatcher).use { js ->
                        js.memoryLimit = 32L * 1024 * 1024
                        js.maxStackSize = 512L * 1024
                        js.evaluationTimeoutMillis = 1_000L
                        js.evaluate<Any?>(bytecode.runtime(js))
                        js.evaluate<Any?>(
                            """
                            __lnr.load((require, module) => {
                                const load = require('cheerio').load;
                                globalThis.$ = load(${JsonPrimitive(html)});
                                module.exports.default = {id: 'chapter'};
                            });
                            delete globalThis.__lnr;
                            """.trimIndent(),
                        )
                        js.evaluationTimeoutMillis = 200L
                        val output =
                            js.evaluate<String>(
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
                                """.trimIndent(),
                            )
                        require(output.length <= MAX_HTML_LENGTH)
                        output
                    }
                }
            }
        }
    }

    private companion object {
        const val MAX_HTML_LENGTH = 1_000_000
        val slots = Semaphore(2)
    }
}
