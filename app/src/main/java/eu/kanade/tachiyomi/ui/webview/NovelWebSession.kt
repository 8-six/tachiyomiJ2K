package eu.kanade.tachiyomi.ui.webview

import android.webkit.WebView
import eu.kanade.tachiyomi.novel.plugin.NovelPluginManager
import eu.kanade.tachiyomi.novel.runtime.webOrigin
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlin.coroutines.resume

internal class NovelWebSession(
    private val plugins: NovelPluginManager,
    private val pluginId: String,
    private val origin: String,
) {
    suspend fun capture(view: WebView) {
        if (view.url?.toHttpUrlOrNull()?.webOrigin() != origin) return
        val snapshot =
            suspendCancellableCoroutine { continuation ->
                view.evaluateJavascript(
                    """
                    (() => {
                        if (location.origin !== ${JsonPrimitive(origin.removeSuffix("/"))}) return null;
                        const read = kind => {
                            try {
                                const storage = window[kind];
                                const values = Object.create(null);
                                let size = 0;
                                for (let i = 0; i < storage.length; i++) {
                                    const key = storage.key(i);
                                    const value = storage.getItem(key);
                                    size += key.length + value.length;
                                    if (size > 16384 || i >= 256) return null;
                                    values[key] = value;
                                }
                                return values;
                            } catch (_) { return null; }
                        };
                        return {local: read("localStorage"), session: read("sessionStorage")};
                    })()
                    """.trimIndent(),
                ) { if (continuation.isActive) continuation.resume(it) }
            }
        if (view.url?.toHttpUrlOrNull()?.webOrigin() != origin || snapshot.length > 200_000) return
        val values = Json.parseToJsonElement(snapshot) as? JsonObject ?: return
        val local = values["local"] as? JsonObject
        val session = values["session"] as? JsonObject
        plugins.saveWebSession(pluginId, origin, local?.toString(), session?.toString())
    }
}
