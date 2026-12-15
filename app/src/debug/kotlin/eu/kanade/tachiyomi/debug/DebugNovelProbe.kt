// ktlint formats raw strings; the plugin source is JavaScript.
@file:Suppress("MultilineRawStringIndentation")

package eu.kanade.tachiyomi.debug

import android.content.Context
import android.util.Log
import eu.kanade.tachiyomi.novel.plugins.AndroidNovelWebviewFetcher
import eu.kanade.tachiyomi.novel.plugins.InMemoryNovelPluginStorage
import eu.kanade.tachiyomi.novel.plugins.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.plugins.NovelJsContext
import eu.kanade.tachiyomi.novel.plugins.NovelJsHost
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import okhttp3.OkHttpClient
import java.io.File

/** Runs a throwaway plugin in QuickJS on the device and logs what it returned. Debug builds only. */
internal object DebugNovelProbe {
    private const val TAG = "TachiDebug"
    private const val PLUGIN_ID = "probe"

    private val PLUGIN =
        """
        "use strict";
        Object.defineProperty(exports, "__esModule", { value: true });
        var fetch_1 = require("@libs/fetch");
        var cheerio_1 = require("cheerio");
        var Plugin = function () {
            function Plugin() {
                this.id = "probe"; this.name = "Probe"; this.site = "https://example.com/"; this.version = "1.0.0";
                this.filters = {};
            }
            Plugin.prototype.popularNovels = function (n) {
                var $ = cheerio_1.load('<div><p>One</p><p>Two</p></div>');
                return Promise.resolve({ doubled: n * 2, paragraphs: $("p").length, js: typeof Promise });
            };
            Plugin.prototype.parseChapter = function (url) {
                return fetch_1.fetchText(url).then(function (t) {
                    var $ = cheerio_1.load(t);
                    return { length: t.length, title: $("title").text() };
                });
            };
            Plugin.prototype.resolveUrl = function (url) {
                return fetch_1.fetchViaWebview(url, {}).then(function (r) {
                    var m = /<title[^>]*>([^<]*)<\/title>/i.exec(r.html || "");
                    return { ok: r.ok, length: (r.html || "").length, title: m ? m[1] : "" };
                });
            };
            return Plugin;
        }();
        exports.default = new Plugin();
        """.trimIndent()

    suspend fun run(
        context: Context,
        url: String,
    ) {
        val cacheDir = File(context.cacheDir, "novel-bytecode").apply { mkdirs() }
        val cache =
            NovelBytecodeCache(cacheDir) {
                context.assets
                    .open("novel/runtime.js")
                    .bufferedReader()
                    .use { it.readText() }
            }

        val host =
            NovelJsHost(
                pluginId = PLUGIN_ID,
                client = OkHttpClient(),
                storage = InMemoryNovelPluginStorage(),
                webview = AndroidNovelWebviewFetcher(context = context),
            )

        NovelJsContext.create(pluginId = PLUGIN_ID, pluginCode = PLUGIN, host = host, bytecode = cache).use { js ->
            Log
                .i(
                    TAG,
                    "quickjs ping=" +
                        js.call("popularNovels", buildJsonArray { add(JsonPrimitive(2)) }),
                )
            Log
                .i(
                    TAG,
                    "quickjs fetch=" +
                        js.call("parseChapter", buildJsonArray { add(JsonPrimitive(url)) }),
                )
            Log
                .i(
                    TAG,
                    "quickjs webview=" +
                        js.call(
                            "resolveUrl",
                            buildJsonArray {
                                add(JsonPrimitive(url))
                                add(JsonPrimitive(false))
                            },
                        ),
                )
        }
    }
}
