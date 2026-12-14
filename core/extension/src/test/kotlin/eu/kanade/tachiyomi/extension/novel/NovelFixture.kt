// The runtime pool owns the plugin contexts and closes them in closeAll.
@file:Suppress("MissingUseCall")

package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.extension.RecordedResponses
import eu.kanade.tachiyomi.novel.plugins.InMemoryNovelPluginStorage
import eu.kanade.tachiyomi.novel.plugins.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.plugins.NovelJsContext
import eu.kanade.tachiyomi.novel.plugins.NovelJsHost
import eu.kanade.tachiyomi.novel.plugins.NovelNetworkPolicy
import eu.kanade.tachiyomi.novel.plugins.NovelRuntimePool
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File

/** A real LNReader plugin from the source-novel-plugins fixtures, answered from recorded responses. */
class NovelFixture private constructor(
    val source: NovelPluginSource,
    val pool: NovelRuntimePool,
) {
    companion object {
        private val fixtures = File("../../source-novel-plugins/src/test/resources/novel/plugins")
        private val runtime = File("../../source-novel-plugins/src/main/assets/novel/runtime.js")

        fun isAvailable(pluginId: String): Boolean = File(fixtures, "$pluginId/plugin.js").isFile && runtime.isFile

        suspend fun <T> withFixture(
            pluginId: String,
            lang: String,
            block: suspend (NovelPluginSource) -> T,
        ): T {
            val fixture = create(pluginId, lang)

            try {
                return block(fixture.source)
            } finally {
                withContext(NonCancellable) { fixture.pool.closeAll() }
            }
        }

        private suspend fun create(
            pluginId: String,
            lang: String,
        ): NovelFixture {
            val meta = createContext(pluginId).use { it.meta }
            val pool = NovelRuntimePool(factory = { id -> createContext(id) })

            return NovelFixture(NovelPluginSource(meta, lang, pool), pool)
        }

        private suspend fun createContext(pluginId: String): NovelJsContext {
            val directory = File(fixtures, pluginId)
            val client = OkHttpClient.Builder().addInterceptor(RecordedResponses(directory)).build()
            val host =
                NovelJsHost(
                    pluginId = pluginId,
                    client = client,
                    storage = InMemoryNovelPluginStorage(),
                    networkPolicy = NovelNetworkPolicy.AllowAll,
                )

            return NovelJsContext.create(
                pluginId = pluginId,
                pluginCode = File(directory, "plugin.js").readText(),
                host = host,
                bytecode = NovelBytecodeCache(null) { runtime.readText() },
            )
        }
    }
}
