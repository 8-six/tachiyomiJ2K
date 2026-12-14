// Integration tests use real dispatchers and own contexts/servers until @AfterEach; ktlint formats raw strings.
@file:Suppress("MultilineRawStringIndentation", "InjectDispatcher", "MissingUseCall")

package eu.kanade.tachiyomi.novel.plugins

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Cookie
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.net.InetAddress
import java.util.concurrent.TimeUnit

private const val SLOW_BODY_BYTES = 60
private const val SLOW_BODY_PERIOD_MILLIS = 250L
private const val SLOW_CALL_TIMEOUT_MILLIS = 1_000L
private const val NANOS_PER_MILLI = 1_000_000L

class NovelPluginSecurityTest {
    private val servers = mutableListOf<MockWebServer>()
    private val opened = mutableListOf<NovelJsContext>()
    private val fetchPluginBody =
        """return fetch_1.fetchApi(this.site + path).then(function (r) { return r.text(); });"""

    @AfterEach
    fun tearDown() {
        opened.forEach(NovelJsContext::close)
        opened.clear()
        servers.forEach(MockWebServer::close)
        servers.clear()
    }

    private fun server(): MockWebServer = MockWebServer().apply { start() }.also(servers::add)

    private suspend fun <T> real(block: suspend () -> T): T = withContext(Dispatchers.Default) { block() }

    private fun runtimeSource(): String = File("src/main/assets/novel/runtime.js").readText()

    private fun plugin(
        site: String,
        body: String,
        id: String = "test",
    ) = """
        "use strict";
        var fetch_1 = require("@libs/fetch");
        var storage_1 = require("@libs/storage");
        exports.default = {
            id: "$id", name: "Test", site: "$site", version: "1.0.0",
            parseChapter: function (path) { $body }
        };
        """.trimIndent()

    private suspend fun open(
        code: String,
        host: NovelJsHost,
        id: String = "test",
    ): NovelJsContext {
        val context =
            NovelJsContext.create(
                pluginId = id,
                pluginCode = code,
                host = host,
                bytecode = NovelBytecodeCache(null) { runtimeSource() },
            )

        opened += context

        return context
    }

    private suspend fun failureOf(block: suspend () -> Unit): Throwable? =
        try {
            block()
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            e
        }

    private fun describe(error: Throwable?): String =
        error?.let { "${it::class.simpleName.orEmpty()}: ${it.message.orEmpty()}" } ?: "null"

    @Test
    fun `public policy blocks loopback, private and metadata addresses`() {
        val policy = NovelNetworkPolicy.PublicOnly
        val blockedHosts =
            listOf(
                "http://localhost/",
                "http://metadata.google.internal/",
                "http://intranet/",
            )

        for (url in blockedHosts) {
            assertFalse(policy.allows(url.toHttpUrl()), "should block $url")
        }

        val blockedAddresses =
            listOf(
                "http://127.0.0.1/",
                "http://10.0.0.5/",
                "http://172.16.0.1/",
                "http://192.168.1.1/",
                "http://169.254.169.254/",
                "http://100.64.0.1/",
                "http://192.0.0.1/",
                "http://198.18.0.1/",
                "http://[::1]/",
                "http://[fc00::1]/",
                "http://[fe80::1]/",
                "http://[::ffff:127.0.0.1]/",
            )

        for (url in blockedAddresses) {
            val parsed = url.toHttpUrl()

            assertFalse(policy.allows(parsed), "should block $url")
            val host = parsed.host.removePrefix("[").removeSuffix("]")

            assertFalse(policy.allows(InetAddress.getByName(host)), "should block host of $url")
        }

        assertTrue(policy.allows("https://example.com/".toHttpUrl()))
        assertTrue(policy.allows("https://www.example.com/path?q=1".toHttpUrl()))
        assertTrue(policy.allows("http://93.184.216.34/".toHttpUrl()))
    }

    @Test
    fun `fetch refuses a local URL under the public policy`() =
        runTest {
            real {
                val server = server()
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                    )
                val js =
                    open(
                        code = plugin(site = server.url("/").toString(), body = fetchPluginBody),
                        host = host,
                    )
                val error = failureOf { NovelPluginApi { m, a -> js.call(m, a) }.parseChapter("x") }

                assertTrue(error is NovelPluginException, "got ${describe(error)}")
                assertEquals(0, server.requestCount)
            }
        }

    @Test
    fun `a redirect to a host outside the policy is refused`() =
        runTest {
            real {
                val allowed = server()
                val blocked = server()

                blocked.enqueue(MockResponse.Builder().body("secret").build())
                allowed.enqueue(
                    MockResponse
                        .Builder()
                        .code(302)
                        .setHeader(name = "Location", value = blocked.url("/secret").toString())
                        .build(),
                )
                val policy =
                    object : NovelNetworkPolicy {
                        override fun allows(url: HttpUrl): Boolean = url.port == allowed.port

                        override fun allows(address: InetAddress): Boolean = true
                    }

                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        networkPolicy = policy,
                    )
                val js =
                    open(
                        code = plugin(site = allowed.url("/").toString(), body = fetchPluginBody),
                        host = host,
                    )
                val error = failureOf { NovelPluginApi { m, a -> js.call(m, a) }.parseChapter("start") }

                assertTrue(error is NovelPluginException, "got ${describe(error)}")
                assertEquals(0, blocked.requestCount)
            }
        }

    @Test
    fun `redirect loops are bounded`() =
        runTest {
            real {
                val server = server()

                repeat(12) {
                    server.enqueue(
                        MockResponse
                            .Builder()
                            .code(302)
                            .setHeader(name = "Location", value = server.url("/loop").toString())
                            .build(),
                    )
                }

                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val js =
                    open(
                        code = plugin(site = server.url("/").toString(), body = fetchPluginBody),
                        host = host,
                    )
                val error = failureOf { NovelPluginApi { m, a -> js.call(m, a) }.parseChapter("loop") }

                assertTrue(error is NovelPluginException, "got ${describe(error)}")
                assertTrue(server.requestCount <= 12)
            }
        }

    @Test
    fun `cross-origin redirects drop authorization and cookie headers`() =
        runTest {
            real {
                val first = server()
                val second = server()

                second.enqueue(MockResponse.Builder().body("ok").build())
                first.enqueue(
                    MockResponse
                        .Builder()
                        .code(302)
                        .setHeader(name = "Location", value = second.url("/target").toString())
                        .build(),
                )
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val body =
                    """
                    return fetch_1.fetchApi(this.site + path, { headers: { Authorization: "Bearer secret", Cookie: "sid=1" } })
                        .then(function (r) { return r.text(); });
                    """.trimIndent()
                val js = open(code = plugin(site = first.url("/").toString(), body = body), host = host)

                assertEquals("ok", NovelPluginApi { m, a -> js.call(m, a) }.parseChapter("start"))
                val firstRequest = first.takeRequest()
                val secondRequest = second.takeRequest()

                assertEquals("Bearer secret", firstRequest.headers["Authorization"])
                assertEquals("sid=1", firstRequest.headers["Cookie"])
                assertNull(secondRequest.headers["Authorization"])
                assertNull(secondRequest.headers["Cookie"])
            }
        }

    @Test
    fun `responses larger than the limit fail before being read`() =
        runTest {
            real {
                val server = server()

                server.enqueue(
                    MockResponse
                        .Builder()
                        .body("x".repeat(NovelJsHost.MAX_RESPONSE_BYTES + 1))
                        .build(),
                )
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val js =
                    open(
                        code = plugin(site = server.url("/").toString(), body = fetchPluginBody),
                        host = host,
                    )
                val error = failureOf { NovelPluginApi { m, a -> js.call(m, a) }.parseChapter("big") }

                assertTrue(error is NovelPluginException, "got ${describe(error)}")
            }
        }

    @Test
    fun `a slow response body stops at the call timeout`() =
        runTest {
            real {
                val server = server()

                val response = MockResponse.Builder().body("x".repeat(SLOW_BODY_BYTES))

                response.throttleBody(
                    bytesPerPeriod = 1,
                    period = SLOW_BODY_PERIOD_MILLIS,
                    unit = TimeUnit.MILLISECONDS,
                )
                server.enqueue(response.build())
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val js =
                    open(
                        code = plugin(site = server.url("/").toString(), body = fetchPluginBody),
                        host = host,
                    )
                val start = System.nanoTime()
                val error =
                    failureOf {
                        js.call(
                            method = "parseChapter",
                            args = JsonArray(listOf(JsonPrimitive("slow"))),
                            timeoutMillis = SLOW_CALL_TIMEOUT_MILLIS,
                        )
                    }

                val elapsedMillis = (System.nanoTime() - start) / NANOS_PER_MILLI

                assertTrue(error is NovelPluginException, "got ${describe(error)}")
                assertTrue(elapsedMillis < SLOW_BODY_BYTES * SLOW_BODY_PERIOD_MILLIS / 2, "took $elapsedMillis ms")
            }
        }

    @Test
    fun `cookies stay isolated between plugins`() =
        runTest {
            real {
                val server = server()

                server.enqueue(
                    MockResponse
                        .Builder()
                        .setHeader(name = "Set-Cookie", value = "session=a1; Path=/; Max-Age=3600")
                        .body("set")
                        .build(),
                )
                server.enqueue(MockResponse.Builder().body("a-ok").build())
                server.enqueue(MockResponse.Builder().body("b-ok").build())
                val cookies = MemoryCookies()
                val client = OkHttpClient()
                val storage = InMemoryNovelPluginStorage()
                val hostA =
                    NovelJsHost(
                        pluginId = "a",
                        client = client,
                        storage = storage,
                        cookies = cookies,
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val hostB =
                    NovelJsHost(
                        pluginId = "b",
                        client = client,
                        storage = storage,
                        cookies = cookies,
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val code = plugin(site = server.url("/").toString(), body = fetchPluginBody)
                val jsA = open(code = code, host = hostA, id = "a")
                val jsB = open(code = code, host = hostB, id = "b")
                val apiA = NovelPluginApi { m, a -> jsA.call(m, a) }
                val apiB = NovelPluginApi { m, a -> jsB.call(m, a) }

                apiA.parseChapter("set")
                apiA.parseChapter("get")
                apiB.parseChapter("get")
                val set = server.takeRequest()
                val getA = server.takeRequest()
                val getB = server.takeRequest()

                assertNull(set.headers["Cookie"])
                assertEquals("session=a1", getA.headers["Cookie"])
                assertNull(getB.headers["Cookie"])
            }
        }

    @Test
    fun `hidden webview fetches stay on the plugin origin`() =
        runTest {
            real {
                val fetched = mutableListOf<String>()
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        webview =
                            NovelWebviewFetcher { url, _, _ ->
                                fetched += url
                                """{"ok":true,"html":"<p>ok</p>"}"""
                            },
                    )

                host.site = "https://example.org/series/"
                val js =
                    open(
                        code =
                            plugin(
                                site = "https://example.org/",
                                body = "return __host.webviewFetch(path, '{}');",
                            ),
                        host = host,
                    )
                val api = NovelPluginApi { m, a -> js.call(m, a) }
                val denied = api.parseChapter("https://evil.org/x")

                assertEquals("""{"ok":false,"html":""}""", denied)
                assertTrue(fetched.isEmpty())
                val allowed = api.parseChapter("https://example.org/chapter/1")

                assertTrue(allowed.contains("ok"))
                assertEquals(listOf("https://example.org/chapter/1"), fetched)
            }
        }

    @Test
    fun `hidden webview fetches obey the network policy`() =
        runTest {
            real {
                val fetched = mutableListOf<String>()
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        webview =
                            NovelWebviewFetcher { url, _, _ ->
                                fetched += url
                                """{"ok":true,"html":"<p>ok</p>"}"""
                            },
                    )
                val js =
                    open(
                        code =
                            plugin(
                                site = "http://192.168.1.10:8080/",
                                body = "return __host.webviewFetch(path, '{}');",
                            ),
                        host = host,
                    )
                val denied = NovelPluginApi { m, a -> js.call(m, a) }.parseChapter("http://192.168.1.10:8080/admin")

                assertEquals("""{"ok":false,"html":""}""", denied)
                assertTrue(fetched.isEmpty())
            }
        }

    @Test
    fun `random bytes and storage values are capped`() =
        runTest {
            real {
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        cookies = NovelPluginCookies.None,
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val js = open(code = plugin(site = "https://example.org/", body = ""), host = host)
                val random =
                    js.evaluate(
                        "(() => { try { __host.randomBytes(65537); return 'ok'; } catch (e) { return 'err'; } })()",
                    ) as? String ?: error("Expected a string result")

                assertEquals("err", random)
                val storageScript =
                    "(() => { try { __host.storageSet('k', 'x'.repeat(1048577), 0); " +
                        "return 'ok'; } catch (e) { return 'err'; } })()"
                val storage = js.evaluate(storageScript) as? String ?: error("Expected a string result")

                assertEquals("err", storage)
            }
        }

    @Test
    fun `invalid chapter response is reported`() =
        runTest {
            real {
                val host =
                    NovelJsHost(
                        pluginId = "test",
                        client = OkHttpClient(),
                        storage = InMemoryNovelPluginStorage(),
                        networkPolicy = NovelNetworkPolicy.AllowAll,
                    )
                val js =
                    open(
                        code = plugin(site = "https://example.org/", body = "return Promise.resolve(123);"),
                        host = host,
                    )
                val error = failureOf { NovelPluginApi { m, a -> js.call(m, a) }.parseChapter("x") }

                assertTrue(error is InvalidChapterResponse, "got ${describe(error)}")
            }
        }

    private class MemoryCookies : NovelPluginCookies {
        private val cookies = mutableMapOf<Pair<String, String>, Cookie>()

        override fun load(
            pluginId: String,
            url: HttpUrl,
        ): List<Cookie> = cookies.filterKeys { it.first == pluginId }.values.filter { it.matches(url) }

        override fun save(
            pluginId: String,
            url: HttpUrl,
            cookies: List<Cookie>,
        ) {
            cookies.forEach { cookie -> this.cookies[pluginId to cookie.domain + cookie.name] = cookie }
        }
    }
}
