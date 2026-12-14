// Real dispatchers; contexts/servers close in @AfterEach; ktlint formats raw strings.
@file:Suppress("MultilineRawStringIndentation", "InjectDispatcher", "MissingUseCall")

package eu.kanade.tachiyomi.novel.plugins

import com.dokar.quickjs.QuickJsException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files

class NovelRuntimeTest {
    private lateinit var server: MockWebServer
    private val storage = InMemoryNovelPluginStorage()
    private val client = OkHttpClient()
    private val runtimeSource by lazy { File("src/main/assets/novel/runtime.js").readText() }
    private val opened = mutableListOf<NovelJsContext>()

    @BeforeEach
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @AfterEach
    fun tearDown() {
        opened.forEach(NovelJsContext::close)
        opened.clear()
        server.close()
    }

    private suspend fun <T> real(block: suspend () -> T): T = withContext(Dispatchers.Default) { block() }

    private fun plugin(
        body: String,
        id: String = "test",
    ) = """
        "use strict";
        Object.defineProperty(exports, "__esModule", { value: true });
        var fetch_1 = require("@libs/fetch");
        var storage_1 = require("@libs/storage");
        var cheerio_1 = require("cheerio");
        var pluginError_1 = require("@libs/pluginError");
        var Plugin = function () {
            function Plugin() {
                this.id = "$id";
                this.name = "Test";
                this.site = "${server.url("/")}";
                this.version = "1.0.0";
                this.filters = { sort: { label: "Sort", type: "Picker", value: "new", options: [{ label: "New", value: "new" }] } };
            }
            $body
            return Plugin;
        }();
        exports.default = new Plugin();
        """.trimIndent()

    private fun host(id: String = "test") =
        NovelJsHost(
            pluginId = id,
            client = client,
            storage = storage,
            networkPolicy = NovelNetworkPolicy.AllowAll,
        )

    private suspend fun open(
        code: String,
        id: String = "test",
        cache: NovelBytecodeCache = NovelBytecodeCache(null) { runtimeSource },
    ): NovelJsContext {
        val context =
            NovelJsContext.create(
                pluginId = id,
                pluginCode = code,
                host = host(id),
                bytecode = cache,
            )

        opened += context

        return context
    }

    private suspend fun NovelJsContext.eval(script: String): String =
        evaluate(script) as? String ?: error("Expected a string result")

    private fun NovelJsContext.api() = NovelPluginApi { method, args -> call(method, args) }

    @Test
    fun `reader script has Cheerio without native host and stops looping`() =
        runTest {
            real {
                val reader = NovelReaderScript(NovelBytecodeCache(null) { runtimeSource })
                val readerScript =
                    "if (typeof __host !== 'undefined' || typeof __lnr !== 'undefined') " +
                        "throw new Error('host'); " +
                        "\$('p').text('After');"
                val html =
                    reader.transform(
                        html = "<p>Before</p>",
                        script = readerScript,
                    )

                assertTrue(html.contains("<p>After</p>"))

                val failed =
                    failureOf {
                        reader.transform(
                            html = "<p>Before</p>",
                            script = "while (true) {}",
                        )
                    }

                assertTrue(failed is QuickJsException || failed is IllegalArgumentException)

                assertEquals(
                    "<p>Before</p>",
                    reader.transformOrOriginal(
                        html = "<p>Before</p>",
                        script = "while (true) {}",
                    ),
                )
            }
        }

    @Test
    fun `loads a plugin and reads its metadata`() =
        runTest {
            real {
                val js = open(plugin("Plugin.prototype.popularNovels = function () { return Promise.resolve([]); };"))

                assertEquals("test", js.meta.id)
                assertEquals("1.0.0", js.meta.version)
                assertEquals(listOf("popularNovels"), js.meta.methods)
                val filters = js.meta.filters ?: error("Missing filters")
                val sortFilter = filters["sort"]?.jsonObject ?: error("Missing sort filter")

                assertEquals("Picker", sortFilter.getValue("type").jsonPrimitive.content)
            }
        }

    @Test
    fun `web APIs behave like in a browser`() =
        runTest {
            real {
                val js = open(plugin(""))

                assertEquals(
                    "https://a.com/c/b?x=1&y=%C3%A9",
                    js.eval("var u = new URL('b?x=1', 'https://a.com/c/d'); u.searchParams.append('y', 'é'); u.href"),
                )
                assertEquals("aGk=|hi", js.eval("btoa('hi') + '|' + atob('aGk=')"))
                assertEquals(
                    "héllo 😀|11",
                    js
                        .eval(
                            "var b = new TextEncoder().encode('héllo 😀'); " +
                                "new TextDecoder().decode(b) + '|' + b.length",
                        ),
                )
                assertEquals("中文", js.eval("new TextDecoder('gbk').decode(new Uint8Array([0xd6, 0xd0, 0xce, 0xc4]))"))
                assertEquals(
                    "hi|6869",
                    js
                        .eval(
                            "Buffer.from('aGk=', 'base64').toString('utf-8') + '|' + Buffer.from('hi').toString('hex')",
                        ),
                )
                assertEquals("a=1&b=x+y", js.eval("new URLSearchParams({ a: '1', b: 'x y' }).toString()"))
                val headersScript =
                    "var h = new Headers({ 'Content-Type': 'text/html' }); " +
                        "h.set('X-A', 'v'); " +
                        "h.get('content-type') + '|' + h.get('x-a')"

                assertEquals(
                    "text/html|v",
                    js.eval(headersScript),
                )
                assertEquals("16", js.eval("String(crypto.getRandomValues(new Uint8Array(16)).length)"))
            }
        }

    @Test
    fun `bundled libraries load`() =
        runTest {
            real {
                val js =
                    open(
                        plugin(
                            """
                            Plugin.prototype.parseChapter = function () {
                                var __DOLLAR__ = cheerio_1.load('<div class="c"><p>One</p><p>Two</p></div>');
                                var dayjs = require("dayjs");
                                var aes = require("@libs/aes");
                                var utils = require("@libs/utils");
                                var key = new Uint8Array(16), nonce = new Uint8Array(12);
                                var sealed = aes.gcm(key, nonce).encrypt(utils.utf8ToBytes("secret"));
                                var opened = utils.bytesToUtf8(aes.gcm(key, nonce).decrypt(sealed));
                                var parsed = [];
                                new (require("htmlparser2").Parser)({ ontext: function (t) { parsed.push(t); } }).end("<b>x</b>");
                                return Promise.resolve([
                                    __DOLLAR__('.c p').map(function (i, e) { return __DOLLAR__(e).text(); }).get().join(','),
                                    dayjs('2024-02-03').format('DD/MM/YYYY'),
                                    opened,
                                    parsed.join(''),
                                    require("urlencode").encode("中 文", "gbk"),
                                    require("@libs/novelStatus").NovelStatus.Completed,
                                    require("@libs/filterInputs").FilterTypes.ExcludableCheckboxGroup,
                                    String(require("@libs/isAbsoluteUrl").isUrlAbsolute("https://a.com/x")),
                                    String(require("domhandler")),
                                ].join('|'));
                            };
                            """.trimIndent().replace(oldValue = "__DOLLAR__", newValue = "$"),
                        ),
                    )
                val result = js.api().parseChapter("x")

                assertEquals("One,Two|03/02/2024|secret|x|%D6%D0%20%CE%C4|Completed|XCheckbox|true|undefined", result)
            }
        }

    @Test
    fun `fetch keeps binary bodies intact and sends headers and forms`() =
        runTest {
            real {
                val bytes = ByteArray(256) { it.toByte() }

                server.enqueue(MockResponse.Builder().body(Buffer().write(bytes)).build())
                server.enqueue(MockResponse.Builder().body("ok").build())
                server.enqueue(MockResponse.Builder().body("ok").build())
                val js =
                    open(
                        plugin(
                            """
                            Plugin.prototype.parseChapter = function (path) {
                                var site = this.site;
                                return fetch_1.fetchApi(site + "bin", { headers: { "X-Test": "1", "Accept-Encoding": "br" } })
                                    .then(function (r) { return r.arrayBuffer(); })
                                    .then(function (buf) {
                                        var a = new Uint8Array(buf), sum = 0;
                                        for (var i = 0; i < a.length; i++) sum += a[i] * (i + 1);
                                        var form = new FormData();
                                        form.append("action", "load");
                                        return fetch_1.fetchApi(site + "form", { method: "POST", body: form }).then(function () {
                                            return fetch_1.fetchApi(site + "params", { method: "POST", body: new URLSearchParams({ q: "a b" }) });
                                        }).then(function () { return a.length + ":" + sum; });
                                    });
                            };
                            """.trimIndent(),
                        ),
                    )

                assertEquals("256:" + (0 until 256).sumOf { it * (it + 1) }, js.api().parseChapter("x"))
                val get = server.takeRequest()

                assertEquals("1", get.headers["X-Test"])
                assertFalse(get.headers["Accept-Encoding"] == "br", "the plugin's Accept-Encoding is dropped")
                val form = server.takeRequest()

                assertTrue(
                    requireNotNull(form.headers["Content-Type"]).startsWith("multipart/form-data; boundary="),
                )
                val formLines = requireNotNull(form.body).utf8().lines()
                val actionField = "name=" + '"' + "action" + '"'

                assertTrue(formLines.any { line -> actionField in line })
                assertTrue("load" in formLines)
                val params = server.takeRequest()

                assertEquals("application/x-www-form-urlencoded;charset=UTF-8", params.headers["Content-Type"])
                assertEquals("q=a+b", requireNotNull(params.body).utf8())
            }
        }

    @Test
    fun `fetchText decodes the charset the plugin asks for`() =
        runTest {
            real {
                server
                    .enqueue(
                        MockResponse.Builder().body(Buffer().write(byteArrayOf(0xd6.toByte(), 0xd0.toByte()))).build(),
                    )
                server.enqueue(
                    MockResponse
                        .Builder()
                        .headers(headersOf("Content-Type", "text/html; charset=Shift_JIS"))
                        .body(Buffer().write("日本".toByteArray(charset("Shift_JIS"))))
                        .build(),
                )
                server.enqueue(
                    MockResponse
                        .Builder()
                        .code(500)
                        .body("x")
                        .build(),
                )
                val js =
                    open(
                        plugin(
                            """
                            Plugin.prototype.parseChapter = function () {
                                var site = this.site, out = [];
                                // One after the other: MockWebServer answers in arrival order
                                return fetch_1.fetchText(site + "gbk", {}, "gbk")
                                    .then(function (r) { out.push(r); return fetch_1.fetchText(site + "sjis"); })
                                    .then(function (r) { out.push(r); return fetch_1.fetchText(site + "fail"); })
                                    .then(function (r) { out.push(r); return out.join("|"); });
                            };
                            """.trimIndent(),
                        ),
                    )

                assertEquals("中|日本|", js.api().parseChapter("x"))
            }
        }

    @Test
    fun `storage persists across contexts and honors expiry`() =
        runTest {
            real {
                val code =
                    plugin(
                        """
                        Plugin.prototype.parseChapter = function (step) {
                            if (step === "write") {
                                storage_1.storage.set("token", { a: 1 });
                                storage_1.storage.set("old", "x", Date.now() - 1000);
                                storage_1.storage.set("gone", "y");
                                storage_1.storage.delete("gone");
                                return Promise.resolve("written");
                            }
                            return Promise.resolve([
                                JSON.stringify(storage_1.storage.get("token")),
                                String(storage_1.storage.get("old")),
                                storage_1.storage.getAllKeys().join(","),
                                String(storage_1.storage.get("old")),
                            ].join("|"));
                        };
                        """.trimIndent(),
                    )

                open(code).api().parseChapter("write")
                opened.forEach(NovelJsContext::close)
                assertEquals(
                    """{"a":1}|undefined|token|undefined""".trimIndent(),
                    open(code).api().parseChapter("read"),
                )
            }
        }

    @Test
    fun `timers wait and can be cancelled`() =
        runTest {
            real {
                val js =
                    open(
                        plugin(
                            """
                            Plugin.prototype.parseChapter = function () {
                                var log = [];
                                var cancelled = setTimeout(function () { log.push("cancelled"); }, 50);
                                clearTimeout(cancelled);
                                var start = Date.now();
                                return new Promise(function (resolve) {
                                    setTimeout(function () { log.push("b"); }, 120);
                                    setTimeout(function () { log.push("a"); }, 30);
                                    var ticks = 0;
                                    var interval = setInterval(function () { if (++ticks === 3) clearInterval(interval); }, 10);
                                    setTimeout(function () { resolve(log.join(",") + "|" + ticks + "|" + (Date.now() - start >= 200)); }, 200);
                                });
                            };
                            """.trimIndent(),
                        ),
                    )

                assertEquals("a,b|3|true", js.api().parseChapter("x"))
            }
        }

    @Test
    fun `plugin errors keep their code`() =
        runTest {
            real {
                server.enqueue(
                    MockResponse
                        .Builder()
                        .code(403)
                        .body("<title>Just a moment...</title>")
                        .build(),
                )
                val js =
                    open(
                        plugin(
                            """
                            Plugin.prototype.parseNovel = function (path) {
                                return fetch_1.fetchApi(this.site + path).then(function (r) { return pluginError_1.checkResponse(r); });
                            };
                            """.trimIndent(),
                        ),
                    )
                val failure = failureOf { js.api().parseNovel("novel/1") }
                val error =
                    failure as? NovelPluginException
                        ?: error("Expected a plugin error, got ${describeError(failure)}")

                assertEquals(NovelPluginException.CLOUDFLARE, error.code)
                assertEquals(403, error.status)
                assertTrue(error.needsWebView)
            }
        }

    @Test
    fun `a runaway plugin is stopped and memory is capped`() =
        runTest {
            real {
                val js =
                    open(
                        plugin(
                            """
                            Plugin.prototype.parseChapter = function (what) {
                                if (what === "loop") { while (true) {} }
                                var big = [];
                                while (true) big.push(new Array(100000).join("x") + big.length);
                            };
                            """.trimIndent(),
                        ),
                    )
                val start = System.currentTimeMillis()
                val loop = failureOf { js.call("parseChapter", JsonArray(listOf(JsonPrimitive("loop"))), 1_000) }

                assertNotNull(loop)
                assertTrue(
                    System.currentTimeMillis() - start < 5_000,
                    "stopped in ${System.currentTimeMillis() - start} ms",
                )
                val memory = failureOf { js.api().parseChapter("memory") }

                assertNotNull(memory)
            }
        }

    @Test
    fun `popularNovels gets the default filters and results decode`() =
        runTest {
            real {
                val js =
                    open(
                        plugin(
                            """
                            Plugin.prototype.popularNovels = function (page, options) {
                                return Promise.resolve([{ name: "N" + page, path: "/n/" + options.filters.sort.value + "/" + options.showLatestNovels, cover: null }, { bad: true }]);
                            };
                            Plugin.prototype.parseNovel = function (path) {
                                return Promise.resolve({ path: path, name: "Book", status: "Ongoing", totalPages: 2, rating: "4.5",
                                    chapters: [{ name: "C1", path: "/c/1", chapterNumber: 1, page: 1, releaseTime: "2024-01-01" }] });
                            };
                            """.trimIndent(),
                        ),
                    )
                val list = js.api().popularNovels(3, showLatestNovels = true)

                assertEquals(
                    NovelItem(name = "N3", path = "/n/new/true", cover = null),
                    list.first(),
                )

                val filtered =
                    buildJsonObject {
                        putJsonObject("sort") {
                            put(key = "type", value = "Picker")
                            put(key = "value", value = "old")
                        }
                    }

                assertEquals(
                    "/n/old/false",
                    js
                        .api()
                        .popularNovels(1, filters = filtered)
                        .first()
                        .path,
                )
                val novel = js.api().parseNovel("/n/1")

                assertEquals(2, novel.totalPages)
                assertEquals(4.5, novel.rating)
                assertEquals("1", novel.chapters.single().page)
                assertEquals(1.0, novel.chapters.single().chapterNumber)
            }
        }

    @Test
    fun `bytecode is cached on disk and reused`() =
        runTest {
            real {
                val dir = Files.createTempDirectory("novel-bytecode").toFile()

                try {
                    val code = plugin("Plugin.prototype.parseChapter = function () { return Promise.resolve('ok'); };")

                    open(code = code, cache = NovelBytecodeCache(dir) { runtimeSource })
                    assertEquals(2, qjscCount(dir))
                    val b = open(code = code, cache = NovelBytecodeCache(dir) { runtimeSource })

                    assertEquals("ok", b.api().parseChapter("x"))
                    // An updated plugin replaces its old bytecode
                    open(
                        code = code.replace(oldValue = "'ok'", newValue = "'new'"),
                        cache = NovelBytecodeCache(dir) { runtimeSource },
                    )
                    assertEquals(2, qjscCount(dir))
                } finally {
                    dir.deleteRecursively()
                }
            }
        }

    @Test
    fun `a plugin id that starts with another id keeps its own bytecode`() =
        runTest {
            real {
                val dir = Files.createTempDirectory("novel-bytecode").toFile()

                try {
                    val code = plugin("Plugin.prototype.parseChapter = function () { return Promise.resolve('ok'); };")
                    val cache = NovelBytecodeCache(dir) { runtimeSource }

                    open(code = code, id = "novel", cache = cache)
                    open(code = code, id = "novel-two", cache = cache)
                    assertEquals(3, qjscCount(dir))
                    cache.remove("novel")
                    assertEquals(2, qjscCount(dir))
                } finally {
                    dir.deleteRecursively()
                }
            }
        }

    @Test
    fun `the pool keeps the most recently used contexts`() =
        runTest {
            real {
                val pool =
                    NovelRuntimePool(maxContexts = 2) { id ->
                        NovelJsContext.create(
                            pluginId = id,
                            pluginCode = plugin(body = "", id = id),
                            host =
                                NovelJsHost(
                                    pluginId = id,
                                    client = client,
                                    storage = storage,
                                    networkPolicy = NovelNetworkPolicy.AllowAll,
                                ),
                            bytecode = NovelBytecodeCache(null) { runtimeSource },
                        )
                    }

                try {
                    pool.use("a") { assertEquals("a", it.meta.id) }
                    pool.use("b") {}
                    pool.use("a") {}
                    pool.use("c") {}
                    assertEquals(listOf("a", "c"), pool.livePluginIds())
                    pool.invalidate("a")
                    assertEquals(listOf("c"), pool.livePluginIds())
                } finally {
                    withContext(NonCancellable) { pool.closeAll() }
                }
            }
        }

    @Test
    fun `a broken plugin fails to load with a clear error`() =
        runTest {
            real {
                val failure = failureOf { open(code = "exports.default = undefined;", id = "broken") }
                val error =
                    failure as? NovelPluginException
                        ?: error("Expected a load error, got ${describeError(failure)}")
                val message = error.message.orEmpty()

                assertNotNull(message)
                assertTrue(message.contains("broken"))
            }
        }

    @Test
    fun `url encoding matches the urlencode package`() {
        assertEquals(
            "a%20b%2F%E4%B8%AD",
            NovelJsHost.urlEncode(
                text = "a b/中",
                charset = "utf-8",
            ),
        )
        assertEquals(
            "中 文",
            NovelJsHost.urlDecode(
                text = "%D6%D0%20%CE%C4",
                charset = "gbk",
            ),
        )
        assertEquals(
            "x",
            NovelJsHost.decode(
                bytes = "x".toByteArray(),
                label = "bogus-charset",
            ),
        )
    }

    private fun qjscCount(dir: File): Int = dir.listFiles()?.count { file -> file.name.endsWith(".qjsc") } ?: 0

    private fun describeError(error: Throwable?): String =
        error?.let { throwable ->
            "${throwable::class.simpleName.orEmpty()}: ${throwable.message.orEmpty()}"
        } ?: "null"

    private suspend fun failureOf(block: suspend () -> Unit): Throwable? =
        try {
            block()
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            e
        }
}
