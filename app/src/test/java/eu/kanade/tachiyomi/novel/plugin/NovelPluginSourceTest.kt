package eu.kanade.tachiyomi.novel.plugin

import eu.kanade.tachiyomi.novel.runtime.InMemoryNovelPluginStorage
import eu.kanade.tachiyomi.novel.runtime.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.runtime.NovelJsContext
import eu.kanade.tachiyomi.novel.runtime.NovelJsHost
import eu.kanade.tachiyomi.novel.runtime.NovelPluginMeta
import eu.kanade.tachiyomi.novel.runtime.NovelRuntimePool
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.TimeZone

// 8SIX: LNReader plugins as sources (novel support, phase 3)
class NovelPluginSourceTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val runtime by lazy { File("src/main/assets/novel/runtime.js").readText() }
    private val pool =
        NovelRuntimePool { id ->
            NovelJsContext.create(
                id,
                PLUGIN,
                NovelJsHost(id, OkHttpClient(), InMemoryNovelPluginStorage()),
                NovelBytecodeCache(null) { runtime },
            )
        }

    @After
    fun tearDown() = runBlocking { pool.closeAll() }

    private fun source(): NovelPluginSource {
        val meta = runBlocking { pool.use("paged") { it.meta } }
        val entry =
            NovelPluginEntry(id = "paged", name = "Paged", site = "https://example.org/", lang = "‎Português", version = "1.2.0", url = "x")
        return NovelPluginSource(InstalledNovelPlugin(entry, meta), pool)
    }

    @Test
    fun `reads LNReader indexes and refuses other repositories`() {
        val index =
            """[{"id":"a","name":"A","site":"https://a.org/","lang":"English",""" +
                """"version":"1.0.0","url":"https://x/a.js","iconUrl":"i"}]"""
        val entries = NovelPluginEntry.parseIndex(index, "https://repo/plugins.min.json")!!
        assertEquals("https://repo/plugins.min.json", entries.single().repoUrl)
        assertEquals("en", entries.single().language)
        assertNull(NovelPluginEntry.parseIndex("""[{"name":"Ext","pkg":"eu.kanade","apk":"a.apk","lang":"en","code":1}]""", "r"))
        assertNull(NovelPluginEntry.parseIndex("""{"meta":{"name":"Repo"}}""", "r"))
        assertNull(NovelPluginEntry.parseIndex("<html></html>", "r"))
    }

    @Test
    fun `source ids are stable and positive`() {
        val id = NovelPluginEntry.sourceIdOf("novelfull")
        assertEquals(id, NovelPluginEntry.sourceIdOf("novelfull"))
        assertTrue(id > 0)
        assertFalse(id == NovelPluginEntry.sourceIdOf("novelfull2"))
    }

    @Test
    fun `versions compare numerically`() {
        assertTrue(NovelPluginEntry.compareVersions("2.10.0", "2.9.1") > 0)
        assertEquals(0, NovelPluginEntry.compareVersions("1.0", "1.0.0"))
        assertTrue(NovelPluginEntry.compareVersions("1.0.0", "1.0.1") < 0)
    }

    @Test
    fun `every language in the LNReader index maps to a code`() {
        val names =
            mapOf(
                "‎العربية" to "ar",
                "বাংলা" to "bn",
                "中文, 汉语, 漢語" to "zh",
                "English" to "en",
                "Français" to "fr",
                "Bahasa Indonesia" to "id",
                "日本語" to "ja",
                "조선말, 한국어" to "ko",
                "Polski" to "pl",
                "Português" to "pt-BR",
                "Русский" to "ru",
                "Español" to "es",
                "ไทย" to "th",
                "Türkçe" to "tr",
                "Українська" to "uk",
                "Tiếng Việt" to "vi",
                "Multi" to "all",
            )
        names.forEach { (name, code) -> assertEquals(name, code, NovelPluginLanguages.isoCode(name)) }
    }

    @Test
    fun `filters map both ways`() {
        val definitions = Json.parseToJsonElement(FILTERS).jsonObject
        val filters = NovelPluginFilters.toFilterList(definitions)
        assertEquals(6, filters.size)
        assertEquals(Json.parseToJsonElement(DEFAULT_VALUES), NovelPluginFilters.toValues(filters))
        assertFalse(NovelPluginFilters.differsFromDefaults(filters, definitions))
        (filters[0] as Filter.Select<*>).state = 0
        (filters[2] as NovelPluginFilters.CheckboxGroup).state[1].state = true
        (filters[3] as NovelPluginFilters.ExcludableGroup).state[1].state = Filter.TriState.STATE_EXCLUDE
        (filters[4] as Filter.Text).state = "a, b"
        val values = NovelPluginFilters.toValues(filters)
        assertEquals("\"rating\"", values["sort"]!!.jsonObject["value"].toString())
        assertEquals("[\"action\",\"drama\"]", values["genres"]!!.jsonObject["value"].toString())
        assertEquals("{\"include\":[\"romance\"],\"exclude\":[\"horror\"]}", values["tags"]!!.jsonObject["value"].toString())
        assertEquals("[\"a\",\"b\"]", values["authors"]!!.jsonObject["value"].toString())
        assertTrue(NovelPluginFilters.differsFromDefaults(filters, definitions))
    }

    @Test
    fun `dates in the shapes plugins use`() {
        val utc = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        try {
            assertEquals(1704067200000, NovelDates.parse("2024-01-01"))
            assertEquals(1704110400000, NovelDates.parse("2024-01-01T12:00:00Z"))
            assertEquals(1704067200000, NovelDates.parse("January 1, 2024"))
            assertEquals(1704067200000, NovelDates.parse("01/01/2024"))
            assertEquals(1704067200000, NovelDates.parse("1704067200"))
            val now = 1704067200000
            assertEquals(now - 2 * 86_400_000L, NovelDates.parse("2 days ago", now))
            assertEquals(0L, NovelDates.parse("sometime"))
            assertEquals(0L, NovelDates.parse(null))
        } finally {
            TimeZone.setDefault(utc)
        }
    }

    @Test
    fun `browses, reads details and joins chapter pages newest first`() {
        val source = source()
        assertEquals("pt-BR", source.lang)
        assertEquals(NovelPluginEntry.sourceIdOf("paged"), source.id)
        val popular = runBlocking { source.getPopularManga(1) }
        assertEquals(listOf("/novel/a"), popular.mangas.map { it.url })
        assertEquals("https://example.org/covers/a.jpg", popular.mangas.single().thumbnail_url)
        assertTrue(popular.hasNextPage)
        assertEquals("latest", runBlocking { source.getLatestUpdates(1) }.mangas.single().title)
        val manga = SManga.create().apply { url = "/novel/a" }
        val details = runBlocking { source.getMangaDetails(manga) }
        assertEquals("Book A", details.title)
        assertEquals(SManga.ON_HIATUS, details.status)
        assertEquals("Fantasy, Drama", details.genre)
        assertEquals("Summary\n\n★ 4.5", details.description)
        val chapters = runBlocking { source.getChapterList(manga) }
        assertEquals(listOf("/c/5", "/c/4", "/c/3", "/c/2", "/c/1"), chapters.map { it.url })
        assertEquals("Ana, Bia", chapters.last().scanlator)
        assertEquals("<p>Text of /c/1</p>", runBlocking { source.getChapterText(chapters.last()) })
        assertEquals("https://example.org/resolved/novel/a", source.getMangaUrl(manga))
        assertEquals("https://other.org/x", source.resolve("https://other.org/x", isNovel = false))
    }

    @Test
    fun `search uses searchNovels, a blank query with filters browses`() {
        val source = source()
        assertEquals("search:dragon:2", runBlocking { source.getSearchManga(2, "dragon", source.getFilterList()) }.mangas.single().title)
        val filters = source.getFilterList()
        (filters[0] as Filter.Select<*>).state = 1
        assertEquals("/novel/views", runBlocking { source.getSearchManga(1, "", filters) }.mangas.single().url)
    }

    @Test
    fun `plugin settings read defaults and store LNReader items`() {
        val storage = InMemoryNovelPluginStorage()
        val definitions =
            Json
                .parseToJsonElement(
                    """{"hideLocked":{"label":"Hide locked","type":"Switch","value":false},""" +
                        """"lang":{"label":"Lang","type":"Select","value":"en","options":[{"label":"EN","value":"en"}]},""" +
                        """"tags":{"label":"Tags","type":"CheckboxGroup","value":["a"],"options":[]},"key":{"label":"Key","value":""}}""",
                ).jsonObject
        val settings = NovelPluginSettings("p", definitions, storage)
        assertFalse(settings.isEmpty)
        assertFalse(settings.getBoolean("hideLocked", true))
        assertEquals("en", settings.getString("lang", null))
        assertEquals(setOf("a"), settings.getStringSet("tags", null))
        settings.putBoolean("hideLocked", true)
        settings.putStringSet("tags", mutableSetOf("b", "c"))
        assertTrue(settings.getBoolean("hideLocked", false))
        assertEquals(setOf("b", "c"), settings.getStringSet("tags", null))
        // The plugin reads storage.get(key) as item.value
        assertEquals("true", Json.parseToJsonElement(storage.get("p", "hideLocked")!!).jsonObject["value"].toString())
        assertTrue(NovelPluginSettings("p", null, storage).isEmpty)
    }

    @Test
    fun `plugin settings reach the plugin through storage`() {
        val storage = InMemoryNovelPluginStorage()
        val code =
            """
            var storage = require("@libs/storage").storage;
            exports.default = { id: "s", name: "S", site: "https://s.org/", version: "1.0.0",
                pluginSettings: { hideLocked: { label: "Hide", type: "Switch", value: false } },
                popularNovels: function () { return Promise.resolve([{ name: String(storage.get("hideLocked")), path: "/x" }]); },
                parseNovel: function () {}, parseChapter: function () {}, searchNovels: function () {} };
            """.trimIndent()
        val settingsPool =
            NovelRuntimePool { id ->
                NovelJsContext.create(id, code, NovelJsHost(id, OkHttpClient(), storage), NovelBytecodeCache(null) { runtime })
            }
        try {
            val meta = runBlocking { settingsPool.use("s") { it.meta } }
            val entry = NovelPluginEntry(id = "s", name = "S", url = "u", version = "1.0.0")
            val source = NovelPluginSource.create(InstalledNovelPlugin(entry, meta), settingsPool, storage)
            assertTrue(source is NovelPluginSource.Configurable)
            (source as NovelPluginSource.Configurable).settings.putBoolean("hideLocked", true)
            assertEquals("true", runBlocking { source.getPopularManga(1) }.mangas.single().title)
        } finally {
            runBlocking { settingsPool.closeAll() }
        }
    }

    @Test
    fun `hidden webview pages stay on the plugin's origin`() {
        assertTrue(HiddenWebViewFetcher.isSameOrigin("https://a.org/c/1", "https://a.org/"))
        assertFalse(HiddenWebViewFetcher.isSameOrigin("https://b.org/c/1", "https://a.org/"))
        assertFalse(HiddenWebViewFetcher.isSameOrigin("http://a.org/c/1", "https://a.org/"))
        assertFalse(HiddenWebViewFetcher.isSameOrigin("file:///etc/passwd", "https://a.org/"))
    }

    @Test
    fun `urls join without doubled or missing slashes`() {
        assertEquals("https://a.org/x", NovelPluginSource.join("https://a.org/", "/x"))
        assertEquals("https://a.org/x", NovelPluginSource.join("https://a.org", "x"))
        assertEquals("https://cdn.org/i.jpg", NovelPluginSource.join("https://a.org/", "//cdn.org/i.jpg"))
        assertTrue(NovelPluginSource.isAbsolute("https://a.org/x"))
        assertFalse(NovelPluginSource.isAbsolute("/novel/a"))
    }

    @Test
    fun `installed plugins are read back from disk`() {
        val dir = temp.newFolder("plugins")
        run {
            val store = NovelPluginStore(dir)
            val entry = NovelPluginEntry(id = "a/b", name = "A", url = "u", version = "1.0.0")
            store.save(entry, NovelPluginMeta(id = "a/b", filters = JsonObject(emptyMap())), "code")
            assertEquals(entry, store.list().single().entry)
            assertEquals("code", store.code("a/b"))
            store.remove("a/b")
            assertTrue(store.list().isEmpty())
        }
    }

    private companion object {
        val FILTERS =
            """
            {
              "sort": {"label": "Sort", "type": "Picker", "value": "views", "options": [{"label": "Rating", "value": "rating"}, {"label": "Views", "value": "views"}]},
              "completed": {"label": "Completed", "type": "Switch", "value": false},
              "genres": {"label": "Genres", "type": "Checkbox", "value": ["action"], "options": [{"label": "Action", "value": "action"}, {"label": "Drama", "value": "drama"}]},
              "tags": {"label": "Tags", "type": "XCheckbox", "value": {"include": ["romance"]}, "options": [{"label": "Romance", "value": "romance"}, {"label": "Horror", "value": "horror"}]},
              "authors": {"label": "Authors", "type": "MultiText", "value": []},
              "title": {"label": "Title", "type": "Text", "value": ""},
              "bogus": {"label": "Unknown", "type": "Slider", "value": 1}
            }
            """.trimIndent()

        const val DEFAULT_VALUES =
            """{"sort":{"type":"Picker","value":"views"},"completed":{"type":"Switch","value":false},""" +
                """"genres":{"type":"Checkbox","value":["action"]},""" +
                """"tags":{"type":"XCheckbox","value":{"include":["romance"],"exclude":[]}},""" +
                """"authors":{"type":"MultiText","value":[]},"title":{"type":"Text","value":""}}"""

        val PLUGIN =
            """
            "use strict";
            exports.default = {
                id: "paged", name: "Paged", site: "https://example.org/", version: "1.2.0",
                filters: { sort: { label: "Sort", type: "Picker", value: "rating", options: [{ label: "Rating", value: "rating" }, { label: "Views", value: "views" }] } },
                popularNovels: function (page, o) {
                    if (o.showLatestNovels) return Promise.resolve([{ name: "latest", path: "/novel/latest" }]);
                    return Promise.resolve([{ name: "A", path: "/novel/" + (o.filters.sort.value === "views" ? "views" : "a"), cover: "/covers/a.jpg" }]);
                },
                searchNovels: function (term, page) { return Promise.resolve([{ name: "search:" + term + ":" + page, path: "/s" }]); },
                parseNovel: function (path) {
                    return Promise.resolve({ path: path, name: "Book A", status: "On Hiatus", genres: "Fantasy, Drama", summary: "Summary", rating: 4.5,
                        totalPages: 3, chapters: [{ name: "1", path: "/c/1", scanlator: ["Ana", "Bia"] }, { name: "2", path: "/c/2" }] });
                },
                parsePage: function (path, page) {
                    var two = [{ name: "3", path: "/c/3" }, { name: "4", path: "/c/4" }];
                    var three = [{ name: "5", path: "/c/5" }, { name: "4 again", path: "/c/4" }];
                    return Promise.resolve({ chapters: page === "2" ? two : three });
                },
                parseChapter: function (path) { return Promise.resolve("<p>Text of " + path + "</p>"); },
                resolveUrl: function (path, isNovel) { return this.site + "resolved" + path; },
            };
            """.trimIndent()
    }
}
