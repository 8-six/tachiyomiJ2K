package eu.kanade.tachiyomi.debug

import android.util.Log
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.extension.novel.NovelPluginSource

/** Debug-only hooks that drive the LNReader plugin backend; results go to logcat under [TAG]. */
internal object DebugNovelPlugins {
    private const val TAG = "TachiDebug"
    private const val SAMPLE_SIZE = 5
    private const val UNKNOWN_ERROR = "unknown error"

    suspend fun index(
        graph: AppGraph,
        url: String,
    ) {
        val result = graph.novelPluginManager.fetchIndex(url)
        val entries = result.getOrNull()

        if (entries != null) {
            Log.i(TAG, "novel index: ${entries.size} entries, sample=${entries.take(SAMPLE_SIZE).map { it.id }}")
        } else {
            val error = result.exceptionOrNull()

            Log.e(TAG, "novel index failed: ${error?.describe() ?: UNKNOWN_ERROR}", error)
        }
    }

    suspend fun install(
        graph: AppGraph,
        url: String,
        pluginId: String,
    ) {
        val entries =
            graph.novelPluginManager.fetchIndex(url).getOrElse { error ->
                Log.e(TAG, "novel install: index failed: ${error.describe()}", error)

                return
            }

        val entry = entries.firstOrNull { plugin -> plugin.id == pluginId }

        if (entry == null) {
            Log.w(TAG, "novel install: $pluginId not in $url")

            return
        }

        val result = graph.novelPluginManager.install(entry)
        val plugin = result.getOrNull()

        if (plugin != null) {
            Log.i(
                TAG,
                "novel install: ${plugin.id} ${plugin.entry.version} meta=${plugin.meta.name} " +
                    "methods=${plugin.meta.methods}",
            )
            dump(graph)
        } else {
            val error = result.exceptionOrNull()

            Log.e(TAG, "novel install $pluginId failed: ${error?.describe() ?: UNKNOWN_ERROR}", error)
        }
    }

    suspend fun uninstall(
        graph: AppGraph,
        pluginId: String,
    ) {
        val isRemoved = graph.novelPluginManager.uninstall(pluginId)

        Log.i(TAG, "novel uninstall: $pluginId removed=$isRemoved")
        dump(graph)
    }

    suspend fun browse(
        graph: AppGraph,
        pluginId: String,
    ) {
        val source = graph.sourceRegistry.get(NovelPluginSource.sourceIdOf(pluginId)) as? NovelPluginSource

        if (source == null) {
            Log.w(TAG, "novel browse: source $pluginId is not registered")
        } else {
            val page = source.getPopularManga(1)
            val manga = page.mangas.firstOrNull()

            Log.i(TAG, "novel popular ${source.name}: ${page.mangas.size} titles, first=${manga?.title ?: "none"}")

            if (manga != null) {
                val details = source.getMangaDetails(manga)
                val chapters = source.getChapterList(manga)
                val chapter = chapters.lastOrNull()

                Log.i(TAG, "novel details: title=${details.title} chapters=${chapters.size}")

                if (chapter != null) {
                    val text = source.getChapterText(chapter)

                    Log.i(TAG, "novel chapter ${chapter.name}: ${text.length} chars")
                }
            }
        }
    }

    fun dump(graph: AppGraph) {
        val plugins = graph.novelPluginManager.installed.value

        Log.i(TAG, "novel installed=${plugins.size}")
        plugins.forEach { plugin ->
            val sourceId = plugin.entry.sourceId

            Log.i(
                TAG,
                "novel plugin ${plugin.id} ${plugin.entry.version} lang=${plugin.entry.language} " +
                    "methods=${plugin.meta.methods.size} sourceId=$sourceId " +
                    "registered=${graph.sourceRegistry.get(sourceId) != null}",
            )
        }
    }
}

private fun Throwable.describe(): String = message ?: javaClass.simpleName
