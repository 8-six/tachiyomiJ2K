package eu.kanade.tachiyomi.network

import android.content.Context
import app.cash.quickjs.QuickJs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Suppress("UnusedParameter") // The Context constructor parameter is fixed by the extension ABI.
class JavaScriptEngine(
    context: Context,
) {
    // The extension ABI fixes this constructor to Context, so callers cannot provide a dispatcher.
    @Suppress("InjectDispatcher", "UNCHECKED_CAST")
    suspend fun <T> evaluate(script: String): T =
        withContext(Dispatchers.IO) {
            QuickJs.create().use { js ->
                js.evaluate(script) as T
            }
        }
}
