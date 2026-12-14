package eu.kanade.tachiyomi.novel.runtime

import kotlinx.coroutines.runBlocking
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// 8SIX: the LNReader plugin runtime (scripts/novel-runtime) on quickjs-kt, with the app's host bindings
class NovelRuntimeTest {
    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var server: MockWebServer
    private val storage = InMemoryNovelPluginStorage()
    private val client = OkHttpClient()
    private val runtimeSource by lazy { File("src/main/assets/novel/runtime.js").readText() }
    private val opened = mutableListOf<NovelJsContext>()

    @Test
    fun `reader script has Cheerio without native host and stops looping`() =
        runBlocking {
            val reader = NovelReaderScript(NovelBytecodeCache(null) { runtimeSource })
            val html =
                reader.transform(
                    "<p>Before</p>",
                    "if (typeof __host !== 'undefined' || typeof __lnr !== 'undefined') throw new Error('host'); $('p').text('After');",
                )
            assertTrue(html.contains("<p>After</p>"))
            assertTrue(runCatching { reader.transform("<p>Before</p>", "while (true) {}") }.isFailure)
        }

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        opened.forEach(NovelJsContext::close)
        server.close()
    }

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

    private fun open(
        code: String,
        id: String = "test",
        cache: NovelBytecodeCache = NovelBytecodeCache(null) { runtimeSource },
    ): NovelJsContext = runBlocking { NovelJsContext.create(id, code, NovelJsHost(id, client, storage), cache) }.also(opened::add)

    private fun NovelJsContext.eval(script: String): String = runBlocking { evaluate(script) as String }

    private fun NovelJsContext.api() = NovelPluginApi { method, args -> call(method, args) }

    @Test
    fun `loads a plugin and reads its metadata`() {
        val js = open(plugin("Plugin.prototype.popularNovels = function () { return Promise.resolve([]); };"))
        assertEquals("test", js.meta.id)
        assertEquals("1.0.0", js.meta.version)
        assertEquals(listOf("popularNovels"), js.meta.methods)
        assertEquals(
            "Picker",
            js.meta.filters!!["sort"]!!
                .jsonObject["type"]!!
                .jsonPrimitive.content,
        )
    }

    @Test
    fun `web APIs behave like in a browser`() {
        val js = open(plugin(""))
        assertEquals(
            "https://a.com/c/b?x=1&y=%C3%A9",
            js.eval("var u = new URL('b?x=1', 'https://a.com/c/d'); u.searchParams.append('y', 'é'); u.href"),
        )
        assertEquals("aGk=|hi", js.eval("btoa('hi') + '|' + atob('aGk=')"))
        assertEquals("héllo 😀|11", js.eval("var b = new TextEncoder().encode('héllo 😀'); new TextDecoder().decode(b) + '|' + b.length"))
        assertEquals("中文", js.eval("new TextDecoder('gbk').decode(new Uint8Array([0xd6, 0xd0, 0xce, 0xc4]))"))
        assertEquals("hi|6869", js.eval("Buffer.from('aGk=', 'base64').toString('utf-8') + '|' + Buffer.from('hi').toString('hex')"))
        assertEquals("a=1&b=x+y", js.eval("new URLSearchParams({ a: '1', b: 'x y' }).toString()"))
        assertEquals(
            "text/html|v",
            js.eval("var h = new Headers({ 'Content-Type': 'text/html' }); h.set('X-A', 'v'); h.get('content-type') + '|' + h.get('x-a')"),
        )
        assertEquals("16", js.eval("String(crypto.getRandomValues(new Uint8Array(16)).length)"))
    }

    @Test
    fun `bundled libraries load`() {
        val js =
            open(
                plugin(
                    """
                    Plugin.prototype.parseChapter = function () {
                        var ${'$'} = cheerio_1.load('<div class="c"><p>One</p><p>Two</p></div>');
                        var dayjs = require("dayjs");
                        var aes = require("@libs/aes");
                        var utils = require("@libs/utils");
                        var key = new Uint8Array(16), nonce = new Uint8Array(12);
                        var sealed = aes.gcm(key, nonce).encrypt(utils.utf8ToBytes("secret"));
                        var opened = utils.bytesToUtf8(aes.gcm(key, nonce).decrypt(sealed));
                        var parsed = [];
                        new (require("htmlparser2").Parser)({ ontext: function (t) { parsed.push(t); } }).end("<b>x</b>");
                        return Promise.resolve([
                            ${'$'}('.c p').map(function (i, e) { return ${'$'}(e).text(); }).get().join(','),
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
                    """,
                ),
            )
        val result = runBlocking { js.api().parseChapter("x") }
        assertEquals("One,Two|03/02/2024|secret|x|%D6%D0%20%CE%C4|Completed|XCheckbox|true|undefined", result)
    }

    @Test
    fun `fetch keeps binary bodies intact and sends headers and forms`() {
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
                    """,
                ),
            )
        assertEquals("256:" + (0 until 256).sumOf { it * (it + 1) }, runBlocking { js.api().parseChapter("x") })
        val get = server.takeRequest()
        assertEquals("1", get.headers["X-Test"])
        assertFalse("the plugin's Accept-Encoding is dropped", get.headers["Accept-Encoding"] == "br")
        val form = server.takeRequest()
        assertTrue(form.headers["Content-Type"]!!.startsWith("multipart/form-data; boundary="))
        assertTrue(form.body!!.utf8().contains("name=\"action\"\r\n\r\nload\r\n"))
        val params = server.takeRequest()
        assertEquals("application/x-www-form-urlencoded;charset=UTF-8", params.headers["Content-Type"])
        assertEquals("q=a+b", params.body!!.utf8())
    }

    @Test
    fun `fetchText decodes the charset the plugin asks for`() {
        server.enqueue(MockResponse.Builder().body(Buffer().write(byteArrayOf(0xd6.toByte(), 0xd0.toByte()))).build())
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
                    """,
                ),
            )
        assertEquals("中|日本|", runBlocking { js.api().parseChapter("x") })
    }

    @Test
    fun `storage persists across contexts and honors expiry`() {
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
                        String(storage_1.localStorage.get()),
                    ].join("|"));
                };
                """,
            )
        runBlocking { open(code).api().parseChapter("write") }
        opened.forEach(NovelJsContext::close)
        assertEquals("""{"a":1}|undefined|token|undefined""", runBlocking { open(code).api().parseChapter("read") })
    }

    @Test
    fun `timers wait and can be cancelled`() {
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
                    """,
                ),
            )
        assertEquals("a,b|3|true", runBlocking { js.api().parseChapter("x") })
    }

    @Test
    fun `plugin errors keep their code`() {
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
                    """,
                ),
            )
        try {
            runBlocking { js.api().parseNovel("novel/1") }
            fail("Expected a plugin error")
        } catch (e: NovelPluginException) {
            assertEquals(NovelPluginException.CLOUDFLARE, e.code)
            assertEquals(403, e.status)
            assertTrue(e.needsWebView)
        }
    }

    @Test
    fun `a runaway plugin is stopped and memory is capped`() {
        val js =
            open(
                plugin(
                    """
                    Plugin.prototype.parseChapter = function (what) {
                        if (what === "loop") { while (true) {} }
                        var big = [];
                        while (true) big.push(new Array(100000).join("x") + big.length);
                    };
                    """,
                ),
            )
        val start = System.currentTimeMillis()
        val loop = runCatching { runBlocking { js.call("parseChapter", JsonArray(listOf(JsonPrimitive("loop"))), 1_000) } }
        assertTrue(loop.isFailure)
        assertTrue("stopped in ${System.currentTimeMillis() - start} ms", System.currentTimeMillis() - start < 5_000)
        val memory = runCatching { runBlocking { js.api().parseChapter("memory") } }
        assertTrue(memory.isFailure)
    }

    @Test
    fun `popularNovels gets the default filters and results decode`() {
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
                    """,
                ),
            )
        val list = runBlocking { js.api().popularNovels(3, showLatestNovels = true) }
        assertEquals(NovelItem("N3", "/n/new/true", null), list.first())
        val filtered =
            buildJsonObject {
                putJsonObject("sort") {
                    put("type", "Picker")
                    put("value", "old")
                }
            }
        assertEquals("/n/old/false", runBlocking { js.api().popularNovels(1, filters = filtered) }.first().path)
        val novel = runBlocking { js.api().parseNovel("/n/1") }
        assertEquals(2, novel.totalPages)
        assertEquals(4.5, novel.rating)
        assertEquals("1", novel.chapters.single().page)
        assertEquals(1.0, novel.chapters.single().chapterNumber)
    }

    @Test
    fun `bytecode is cached on disk and reused`() {
        val dir = temp.newFolder("bytecode")
        val code = plugin("Plugin.prototype.parseChapter = function () { return Promise.resolve('ok'); };")
        val first = System.nanoTime()
        val a = open(code, cache = NovelBytecodeCache(dir) { runtimeSource })
        val cold = (System.nanoTime() - first) / 1_000_000
        assertEquals(2, dir.listFiles()!!.count { it.name.endsWith(".qjsc") })
        val second = System.nanoTime()
        val b = open(code, cache = NovelBytecodeCache(dir) { runtimeSource })
        val warm = (System.nanoTime() - second) / 1_000_000
        assertEquals("ok", runBlocking { b.api().parseChapter("x") })
        println("Novel runtime start: compile $cold ms, from bytecode $warm ms, heap ${a.memoryUsedBytes shr 10} KB")
        // An updated plugin replaces its old bytecode
        open(code.replace("'ok'", "'new'"), cache = NovelBytecodeCache(dir) { runtimeSource })
        assertEquals(2, dir.listFiles()!!.count { it.name.endsWith(".qjsc") })
    }

    @Test
    fun `the pool keeps the most recently used contexts`() {
        val pool =
            NovelRuntimePool(maxContexts = 2) { id ->
                NovelJsContext.create(id, plugin("", id), NovelJsHost(id, client, storage), NovelBytecodeCache(null) { runtimeSource })
            }
        runBlocking {
            pool.use("a") { assertEquals("a", it.meta.id) }
            pool.use("b") {}
            pool.use("a") {}
            pool.use("c") {}
            assertEquals(listOf("a", "c"), pool.livePluginIds())
            pool.invalidate("a")
            assertEquals(listOf("c"), pool.livePluginIds())
            pool.closeAll()
        }
    }

    @Test
    fun `a broken plugin fails to load with a clear error`() {
        try {
            open("exports.default = undefined;", id = "broken")
            fail("Expected a load error")
        } catch (e: NovelPluginException) {
            assertNotNull(e.message)
            assertTrue(e.message!!, e.message!!.contains("broken"))
        }
    }

    @Test
    fun `url encoding matches the urlencode package`() {
        assertEquals("a%20b%2F%E4%B8%AD", NovelJsHost.urlEncode("a b/中", "utf-8"))
        assertEquals("中 文", NovelJsHost.urlDecode("%D6%D0%20%CE%C4", "gbk"))
        assertEquals(
            "x",
            NovelJsHost.decode("x".toByteArray(), "bogus-charset"),
        )
    }
}
