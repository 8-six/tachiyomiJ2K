// Real dispatchers: the plugin runs in QuickJS on its own thread, which virtual time cannot drive.
// MockWebServer owns its dispatcher and buffers; ktlint formats raw strings while JSON/JS fixtures keep their layout.
@file:Suppress("InjectDispatcher", "MissingUseCall", "MultilineRawStringIndentation")

package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.extension.RecordedResponses
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.novel.plugins.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.plugins.NovelLogger
import eu.kanade.tachiyomi.novel.plugins.NovelNetworkPolicy
import eu.kanade.tachiyomi.novel.plugins.NovelPluginException
import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import eu.kanade.tachiyomi.novel.plugins.NovelWebviewFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class NovelPluginManagerTest {
    @TempDir
    lateinit var dir: File

    private val servers = mutableListOf<MockWebServer>()

    @AfterEach
    fun tearDown() {
        servers.forEach(MockWebServer::close)
    }

    @Test
    fun `a repository index and plugin are downloaded, installed and registered`() =
        runTest {
            withContext(Dispatchers.Default) {
                val server = startServer()
                val base = server.url("/").toString().removeSuffix("/")
                val code = pluginCode(id = "demo", version = "1.2.3")
                val icon = byteArrayOf(9, 8, 7)

                val index =
                    """
                    [
                      {"id":"demo","name":"Demo","site":"https://demo.example/","lang":"English",
                      "version":"1.2.3","url":"$base/plugin.js","iconUrl":"$base/icon.png"}
                    ]
                    """.trimIndent()

                server.enqueue(MockResponse.Builder().body(index).build())
                server.enqueue(MockResponse.Builder().body(code).build())
                server.enqueue(MockResponse.Builder().body(Buffer().write(icon)).build())

                val harness = Harness()

                try {
                    val entries = harness.manager.fetchIndex("$base/index.json").getOrThrow()
                    val entry = entries.single()

                    assertEquals("$base/index.json", entry.repoUrl)
                    assertEquals("en", entry.language)

                    val installed = harness.manager.install(entry).getOrThrow()

                    assertEquals("demo", installed.id)
                    assertEquals("1.2.3", installed.meta.version)
                    assertEquals(
                        listOf("demo"),
                        harness.manager.installed.value
                            .map { it.id },
                    )
                    assertEquals(code, harness.store.code("demo"))
                    assertEquals(icon.toList(), harness.store.icon("demo")?.toList())
                    assertEquals("demo", harness.manager.pluginIdOfSource(entry.sourceId))
                    assertTrue(harness.registry.get(entry.sourceId) is NovelPluginSource)
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    @Test
    fun `metadata with another id is rejected before it touches the store or registry`() =
        runTest {
            withContext(Dispatchers.Default) {
                val harness = Harness()

                try {
                    val result =
                        harness.manager.install(
                            entry = entry("demo"),
                            code = pluginCode(id = "other", version = "1.0.0"),
                        )

                    assertTrue(result.isFailure)
                    assertTrue(result.exceptionOrNull() is NovelPluginException)
                    assertTrue(harness.store.list().isEmpty())
                    assertTrue(
                        harness.manager.installed.value
                            .isEmpty(),
                    )
                    assertTrue(harness.registry.sources.isEmpty())
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    @Test
    fun `an update replaces the plugin and its source and a failed update keeps the old version`() =
        runTest {
            withContext(Dispatchers.Default) {
                val harness = Harness()

                try {
                    val first =
                        harness.manager
                            .install(entry("demo"), pluginCode(id = "demo", version = "1.0.0"))
                            .getOrThrow()
                    val firstSource = harness.registry.get(first.entry.sourceId)

                    val second =
                        harness.manager
                            .install(entry("demo", version = "2.0.0"), pluginCode(id = "demo", version = "2.0.0"))
                            .getOrThrow()
                    val secondSource = harness.registry.get(second.entry.sourceId)

                    assertFalse(firstSource === secondSource)
                    assertEquals(1, harness.manager.installed.value.size)
                    assertEquals(
                        "2.0.0",
                        harness.manager.installed.value
                            .single()
                            .entry
                            .version,
                    )
                    assertEquals(1, harness.registry.sources.size)

                    val failed =
                        harness.manager
                            .install(entry("demo", version = "3.0.0"), pluginCode(id = "wrong", version = "3.0.0"))

                    assertTrue(failed.isFailure)
                    assertEquals(
                        "2.0.0",
                        harness.manager.installed.value
                            .single()
                            .entry
                            .version,
                    )
                    assertSame(secondSource, harness.registry.get(second.entry.sourceId))
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    @Test
    fun `reloadInstalled loads saved plugins and uninstall clears the source and storage`() =
        runTest {
            withContext(Dispatchers.Default) {
                val harness = Harness()

                try {
                    val meta = NovelPluginMeta(id = "demo", name = "Demo", site = "https://demo.example/")

                    harness.store
                        .save(entry = entry("demo"), meta = meta, code = pluginCode(id = "demo", version = "1.0.0"))

                    harness.manager.reloadInstalled()

                    assertEquals(
                        listOf("demo"),
                        harness.manager.installed.value
                            .map { it.id },
                    )
                    assertTrue(harness.registry.get(NovelPluginSource.sourceIdOf("demo")) is NovelPluginSource)
                    harness.storage.set(pluginId = "demo", key = "token", value = "secret", expires = 0)

                    assertTrue(harness.manager.uninstall("demo"))
                    assertTrue(
                        harness.manager.installed.value
                            .isEmpty(),
                    )
                    assertNull(harness.registry.get(NovelPluginSource.sourceIdOf("demo")))
                    assertTrue(harness.store.list().isEmpty())
                    assertNull(harness.storage.get(pluginId = "demo", key = "token"))
                    assertFalse(harness.manager.uninstall("demo"))
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    @Test
    fun `a missing reader script of an installed plugin is fetched once`() =
        runTest {
            withContext(Dispatchers.Default) {
                val server = startServer()
                val script = "$('.ad').remove();"
                val harness = Harness()

                server.enqueue(MockResponse.Builder().body(script).build())

                try {
                    val entry = entry("demo").copy(customJS = server.url("/reader.js").toString())

                    harness.store
                        .save(entry = entry, meta = meta("demo"), code = pluginCode(id = "demo", version = "1.0.0"))
                    harness.store
                        .save(
                            entry = entry("plain"),
                            meta = meta("plain"),
                            code = pluginCode(id = "plain", version = "1.0.0"),
                        )
                    harness.manager.reloadInstalled()

                    assertNull(harness.store.readerScript("demo"))
                    assertEquals(1, harness.manager.backfillReaderScripts())
                    assertEquals(script, harness.store.readerScript("demo"))
                    assertNull(harness.store.readerScript("plain"))
                    assertEquals(0, harness.manager.backfillReaderScripts())
                    assertEquals(1, server.requestCount)
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    @Test
    fun `a failed reader script download is tolerated and tried again later`() =
        runTest {
            withContext(Dispatchers.Default) {
                val server = startServer()
                val harness = Harness()

                server.enqueue(MockResponse.Builder().code(500).build())
                server.enqueue(MockResponse.Builder().body("void 0;").build())

                try {
                    val entry = entry("demo").copy(customJS = server.url("/reader.js").toString())

                    harness.store
                        .save(entry = entry, meta = meta("demo"), code = pluginCode(id = "demo", version = "1.0.0"))
                    harness.manager.reloadInstalled()

                    assertEquals(0, harness.manager.backfillReaderScripts())
                    assertNull(harness.store.readerScript("demo"))
                    assertTrue(harness.registry.get(entry.sourceId) is NovelPluginSource)
                    assertEquals(1, harness.manager.backfillReaderScripts())
                    assertEquals("void 0;", harness.store.readerScript("demo"))
                    assertEquals(2, server.requestCount)
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    @Test
    fun `a real recorded LNReader plugin is installed and serves a source`() =
        runTest {
            assumeTrue(NovelFixture.isAvailable("riwyat"), "Missing riwyat fixture")

            withContext(Dispatchers.Default) {
                val fixture = File("../../source-novel-plugins/src/test/resources/novel/plugins/riwyat")
                val client = OkHttpClient.Builder().addInterceptor(RecordedResponses(fixture)).build()
                val harness = Harness(client = { client })

                try {
                    val entry =
                        NovelPluginEntry(
                            id = "riwyat",
                            name = "Riwyat",
                            site = "https://cenele.com/",
                            lang = "‎العربية",
                            version = "2.5.1",
                            url = "https://repo.example/riwyat.js",
                        )
                    val installed =
                        harness.manager
                            .install(entry, File(fixture, "plugin.js").readText())
                            .getOrThrow()
                    val source =
                        (harness.registry.get(installed.entry.sourceId) ?: error("source missing"))
                            as NovelPluginSource

                    assertEquals("ar", source.lang)
                    val popular = source.getPopularManga(1)
                    val manga = popular.mangas.first()
                    val details = source.getMangaDetails(manga)
                    val chapters = source.getChapterList(manga)

                    assertEquals(12, popular.mangas.size)
                    assertEquals("العبقري القتالي الذي يتذكر كل شيء", manga.title)
                    assertEquals(manga.title, details.title)
                    assertEquals(24, chapters.size)
                    assertTrue(source.getChapterText(chapters.last()).length == 16_099)
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    @Test
    fun `a repository index of another format fails`() =
        runTest {
            withContext(Dispatchers.Default) {
                val server = startServer()

                server.enqueue(MockResponse.Builder().body("""{"name":"not an index"}""").build())
                val harness = Harness()

                try {
                    val result = harness.manager.fetchIndex(server.url("/index.json").toString())

                    assertTrue(result.isFailure)
                    assertTrue(result.exceptionOrNull() is NovelPluginException)
                } finally {
                    withContext(NonCancellable) { harness.manager.close() }
                }
            }
        }

    private fun startServer(): MockWebServer {
        val server =
            MockWebServer().also { instance ->
                instance.start()
                servers += instance
            }

        return server
    }

    private fun entry(
        id: String,
        version: String = "1.0.0",
    ) = NovelPluginEntry(
        id = id,
        name = id,
        site = "https://$id.example/",
        lang = "English",
        version = version,
        url = "https://repo.example/$id.js",
    )

    private fun meta(id: String) = NovelPluginMeta(id = id, name = id, site = "https://$id.example/")

    private fun pluginCode(
        id: String,
        version: String,
    ): String =
        """
        "use strict";
        var Plugin = function () {
            function Plugin() {
                this.id = "$id";
                this.name = "Plugin $id";
                this.site = "https://$id.example/";
                this.version = "$version";
                this.filters = {};
            }
            Plugin.prototype.popularNovels = function () {
                return Promise.resolve({ items: [], hasMore: false });
            };
            return Plugin;
        }();
        exports.default = new Plugin();
        """.trimIndent()

    private fun runtimeSource(): String = File("../../source-novel-plugins/src/main/assets/novel/runtime.js").readText()

    private inner class Harness(
        client: () -> OkHttpClient = { OkHttpClient() },
    ) {
        val store = NovelPluginStore(File(dir, "plugins"))
        val storage = FileNovelPluginStorage(File(dir, "storage"))
        val registry = SourceRegistry()
        val manager =
            NovelPluginManager(
                store = store,
                registry = registry,
                client = client,
                storage = storage,
                bytecode = NovelBytecodeCache(File(dir, "bytecode")) { runtimeSource() },
                webview = NovelWebviewFetcher.Unavailable,
                logger = NovelLogger { _, _, _ -> },
                ioDispatcher = Dispatchers.IO,
                defaultDispatcher = Dispatchers.Default,
                networkPolicy = NovelNetworkPolicy.AllowAll,
            )
    }
}
