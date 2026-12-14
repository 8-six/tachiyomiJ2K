// Integration tests use real dispatchers/timers and own OkHttp resources until the test finishes.
@file:Suppress("InjectDispatcher", "MissingUseCall")

package eu.kanade.tachiyomi.novel.plugins

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Real LNReader plugins (src/test/resources/novel/plugins/<id>/plugin.js) against responses recorded from their
 * sites: the popular list, a search, a novel page with its chapter list, and the first chapter.
 *
 * To record again (needs network): set NOVEL_RECORD=riwyat,novelfull and run this test. Recording downloads the
 * plugin from the LNReader repository index.
 */
class NovelPluginFixturesTest {
    @Serializable
    data class Summary(
        val popularCount: Int,
        val firstTitle: String,
        val searchTerm: String,
        val novelName: String,
        val chapterCount: Int,
        val firstChapter: String,
        val chapterTextLength: Int,
        val chapterStart: String,
    )

    @Serializable
    private data class IndexEntry(
        val id: String,
        val url: String,
        val version: String = "",
    )

    @ParameterizedTest(name = "{0}")
    @MethodSource("plugins")
    fun `browses a novel and reads a chapter`(pluginId: String) {
        runTest {
            withContext(Dispatchers.Default) {
                verifyPlugin(pluginId)
            }
        }
    }

    private suspend fun verifyPlugin(pluginId: String) {
        val dir = File(root, pluginId)
        val isRecording = pluginId in recordIds

        if (isRecording) downloadPlugin(dir, pluginId)
        assumeTrue(File(dir, "plugin.js").isFile, "No fixture for $pluginId")

        val context = createContext(dir, pluginId, isRecording)

        context.use {
            val summary = readSummary(pluginId, context)

            verifySummary(dir, summary, isRecording)
        }
    }

    private suspend fun createContext(
        dir: File,
        pluginId: String,
        isRecording: Boolean,
    ): NovelJsContext {
        val cookies = if (isRecording && pluginId !in NO_COOKIE_JAR) MemoryCookies() else NovelPluginCookies.None
        val builder =
            OkHttpClient
                .Builder()
                .addInterceptor { chain ->
                    val request = chain.request()
                    val withAgent =
                        if (request.header("User-Agent") == null) {
                            request.newBuilder().header(name = "User-Agent", value = USER_AGENT).build()
                        } else {
                            request
                        }

                    chain.proceed(withAgent)
                }

        builder.addInterceptor(NovelFixtureInterceptor(dir, isRecording))
        val client = builder.readTimeout(30, TimeUnit.SECONDS).build()
        val host =
            NovelJsHost(
                pluginId = pluginId,
                client = client,
                storage = InMemoryNovelPluginStorage(),
                cookies = cookies,
                networkPolicy = NovelNetworkPolicy.AllowAll,
            )

        return NovelJsContext.create(
            pluginId = pluginId,
            pluginCode = File(dir, "plugin.js").readText(),
            host = host,
            bytecode = NovelBytecodeCache(null) { runtime },
        )
    }

    private suspend fun readSummary(
        pluginId: String,
        context: NovelJsContext,
    ): Summary {
        val api = NovelPluginApi { method, args -> context.call(method, args) }
        val popular = api.popularNovels(page = 1)

        assertTrue(popular.isNotEmpty(), "$pluginId: popular list is empty")
        popular.forEach { entry ->
            assertTrue(entry.name.isNotBlank() && entry.path.isNotBlank(), "$pluginId: blank entry $entry")
        }

        val term =
            popular
                .first()
                .name
                .split(' ')
                .maxBy { word -> word.length }

        if (context.meta.has("searchNovels")) api.searchNovels(term = term, page = 1)

        val novel = api.parseNovel(path = popular.first().path)
        val chapters =
            if (novel.chapters.isEmpty() && novel.totalPages ?: 0 > 0) {
                api.parsePage(path = novel.path.ifEmpty { popular.first().path }, page = "1").chapters
            } else {
                novel.chapters
            }

        assertTrue(chapters.isNotEmpty(), "$pluginId: no chapters in ${popular.first().path}")
        val text = api.parseChapter(path = chapters.first().path)
        val plain = text.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()

        assertTrue(plain.length > 200, "$pluginId: chapter text too short: $plain")

        return Summary(
            popularCount = popular.size,
            firstTitle = popular.first().name,
            searchTerm = term,
            novelName = novel.name,
            chapterCount = chapters.size,
            firstChapter = chapters.first().name,
            chapterTextLength = text.length,
            chapterStart = plain.take(40),
        )
    }

    private fun verifySummary(
        dir: File,
        summary: Summary,
        isRecording: Boolean,
    ) {
        val expected = File(dir, "expected.json")

        if (isRecording) {
            expected.writeText(json.encodeToString(Summary.serializer(), summary) + "\n")
        } else {
            assertEquals(json.decodeFromString(Summary.serializer(), expected.readText()), summary)
        }
    }

    private fun downloadPlugin(
        dir: File,
        pluginId: String,
    ) {
        dir.deleteRecursively()
        dir.mkdirs()
        val index = readText(URI(INDEX_URL))
        val entry =
            json
                .decodeFromString(ListSerializer(IndexEntry.serializer()), index)
                .first { it.id == pluginId }

        val url = entry.url
        val parsed = url.toHttpUrl()
        val fileUrl =
            URI(
                parsed
                    .newBuilder()
                    .query(null)
                    .fragment(null)
                    .build()
                    .toString(),
            )

        File(dir, "plugin.js").writeText(readText(fileUrl))
        File(dir, "source.txt").writeText("$url\nversion ${entry.version}\n")
    }

    private fun readText(uri: URI): String =
        uri
            .toURL()
            .openStream()
            .bufferedReader()
            .use { reader -> reader.readText() }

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

    companion object {
        private val root: File by lazy {
            val loader = NovelPluginFixturesTest::class.java.classLoader ?: error("Missing class loader")

            File(requireNotNull(loader.getResource("novel/plugins")) { "Missing fixture directory" }.toURI())
        }
        private val runtime by lazy { File("src/main/assets/novel/runtime.js").readText() }
        private const val INDEX_URL =
            "https://raw.githubusercontent.com/LNReader/lnreader-plugins/plugins/v3.0.0/.dist/plugins.min.json"
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) Tachi"
        private val json = Json { prettyPrint = true }
        private val NO_COOKIE_JAR = setOf("yomou.syosetu")
        private val recordIds =
            System
                .getenv("NOVEL_RECORD")
                .orEmpty()
                .splitToSequence(',')
                .map(String::trim)
                .filter(String::isNotEmpty)
                .toSet()

        @JvmStatic
        fun plugins(): List<String> = (root.list()?.toList().orEmpty() + recordIds).distinct().sorted()
    }
}
