package eu.kanade.tachiyomi.novel.runtime

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Real LNReader plugins (app/src/test/resources/novel/plugins/<id>/plugin.js) against responses recorded from their
 * sites: the popular list, a search, a novel page with its chapter list, and the first chapter.
 *
 * To record again (needs network): `NOVEL_RECORD=riwyat,novelfull ./gradlew :app:testDevDebugUnitTest --tests
 * '*NovelPluginFixturesTest*'`. Recording downloads the plugin from the LNReader repository index.
 */
@RunWith(Parameterized::class)
class NovelPluginFixturesTest(
    private val pluginId: String,
) {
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

    private val dir = File(ROOT, pluginId)
    private val recording = pluginId in recordIds

    @Test
    fun `browses a novel and reads a chapter`() {
        if (recording) downloadPlugin()
        assumeTrue("No fixture for $pluginId", File(dir, "plugin.js").isFile)
        val client =
            OkHttpClient
                .Builder()
                // Replays never reach OkHttp's cookie handling; recording keeps cookies only where the JVM can parse them
                .cookieJar(if (recording && pluginId !in NO_COOKIE_JAR) MemoryCookieJar() else CookieJar.NO_COOKIES)
                .addInterceptor { chain ->
                    val request = chain.request()
                    chain.proceed(
                        if (request.header("User-Agent") ==
                            null
                        ) {
                            request.newBuilder().header("User-Agent", USER_AGENT).build()
                        } else {
                            request
                        },
                    )
                }.addInterceptor(NovelFixtureInterceptor(dir, recording))
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
        val host = NovelJsHost(pluginId, client, InMemoryNovelPluginStorage()) { id, level, message -> println("[$id/$level] $message") }
        val start = System.nanoTime()
        val context =
            runBlocking { NovelJsContext.create(pluginId, File(dir, "plugin.js").readText(), host, NovelBytecodeCache(null) { RUNTIME }) }
        val loadMillis = (System.nanoTime() - start) / 1_000_000
        context.use {
            val api = NovelPluginApi { method, args -> context.call(method, args) }
            val summary =
                runBlocking {
                    val popular = api.popularNovels(1)
                    assertTrue("$pluginId: popular list is empty", popular.isNotEmpty())
                    popular.forEach { assertTrue("$pluginId: blank entry $it", it.name.isNotBlank() && it.path.isNotBlank()) }
                    val term =
                        popular
                            .first()
                            .name
                            .split(' ')
                            .maxBy { it.length }
                    if (context.meta.has("searchNovels")) api.searchNovels(term, 1)
                    val novel = api.parseNovel(popular.first().path)
                    var chapters = novel.chapters
                    if (chapters.isEmpty() &&
                        (novel.totalPages ?: 0) > 0
                    ) {
                        chapters = api.parsePage(novel.path.ifEmpty { popular.first().path }, "1").chapters
                    }
                    assertTrue("$pluginId: no chapters in ${popular.first().path}", chapters.isNotEmpty())
                    val text = api.parseChapter(chapters.first().path)
                    val plain = text.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                    assertTrue("$pluginId: chapter text too short: $plain", plain.length > 200)
                    Summary(
                        popular.size,
                        popular.first().name,
                        term,
                        novel.name,
                        chapters.size,
                        chapters.first().name,
                        text.length,
                        plain.take(40),
                    )
                }
            println("$pluginId: loaded in $loadMillis ms, heap ${context.memoryUsedBytes shr 10} KB, $summary")
            val expected = File(dir, "expected.json")
            if (recording) {
                expected.writeText(json.encodeToString(Summary.serializer(), summary) + "\n")
            } else {
                assertEquals(json.decodeFromString(Summary.serializer(), expected.readText()), summary)
            }
        }
    }

    private fun downloadPlugin() {
        dir.deleteRecursively()
        dir.mkdirs()
        val index = URI(INDEX_URL).toURL().readText()
        val entry =
            Json.parseToJsonElement(index).let { it as kotlinx.serialization.json.JsonArray }.first {
                (it as kotlinx.serialization.json.JsonObject)["id"].toString().trim('"') == pluginId
            } as kotlinx.serialization.json.JsonObject
        val url = entry["url"].toString().trim('"')
        val parsed = java.net.URL(url)
        File(dir, "plugin.js").writeText(URI(URI(parsed.protocol, parsed.host, parsed.path, null).toASCIIString()).toURL().readText())
        File(dir, "source.txt").writeText("$url\nversion ${entry["version"].toString().trim('"')}\n")
    }

    private class MemoryCookieJar : CookieJar {
        private val cookies = mutableMapOf<String, Cookie>()

        override fun saveFromResponse(
            url: HttpUrl,
            cookies: List<Cookie>,
        ) = cookies.forEach { this.cookies[it.domain + it.name] = it }

        override fun loadForRequest(url: HttpUrl): List<Cookie> = cookies.values.filter { it.matches(url) }
    }

    companion object {
        private val ROOT = File("src/test/resources/novel/plugins")
        private val RUNTIME by lazy { File("src/main/assets/novel/runtime.js").readText() }
        private const val INDEX_URL = "https://raw.githubusercontent.com/LNReader/lnreader-plugins/plugins/v3.0.0/.dist/plugins.min.json"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
        private val json = Json { prettyPrint = true }

        /** Sites whose cookies need OkHttp's public suffix list, which the JVM build of the tests lacks. */
        private val NO_COOKIE_JAR = setOf("yomou.syosetu")
        private val recordIds =
            System
                .getenv("NOVEL_RECORD")
                ?.split(',')
                ?.map(String::trim)
                ?.filter(String::isNotEmpty)
                .orEmpty()
                .toSet()

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun plugins(): List<String> = ((ROOT.list()?.toList() ?: emptyList()) + recordIds).distinct().sorted()
    }
}
