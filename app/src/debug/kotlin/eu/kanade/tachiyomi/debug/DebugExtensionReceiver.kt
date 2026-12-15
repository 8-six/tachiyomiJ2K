package eu.kanade.tachiyomi.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.extension.InstallState
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.novel.plugins.NovelPluginException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.IOException

/**
 * Debug-only hooks driven by adb broadcasts; results go to logcat under [TAG]. Actions (suffix of the package name):
 * DUMP, REFRESH, TRUST, POPULAR, INSTALL (`--es pkg <package>`), FETCH and QUICKJS (`--es pkg <url>`), and
 * NOVEL_INDEX (`--es pkg <index url>`), NOVEL_INSTALL (`--es pkg <index url> --es id <plugin id>`), NOVEL_UNINSTALL,
 * NOVEL_BROWSE (`--es pkg <plugin id>`) and NOVEL_SOURCES for the LNReader plugin backend.
 */
class DebugExtensionReceiver : BroadcastReceiver() {
    @Suppress("SuspendFunSwallowedCancellation") // Only extension failures are logged; cancellation is not caught.
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val graph = (context.applicationContext as App).graph
        val action = intent.action.orEmpty().removePrefix("${context.packageName}.")
        val argument = intent.getStringExtra(EXTRA_PKG).orEmpty()
        val id = intent.getStringExtra(EXTRA_ID).orEmpty()

        scope.launch {
            try {
                handle(context = context, graph = graph, action = action, argument = argument, id = id)
            } catch (e: IOException) {
                Log.e(TAG, FAILED, e)
            } catch (e: IllegalStateException) {
                Log.e(TAG, FAILED, e)
            } catch (e: NovelPluginException) {
                Log.e(TAG, FAILED, e)
            }
        }
    }

    private suspend fun handle(
        context: Context,
        graph: AppGraph,
        action: String,
        argument: String,
        id: String,
    ) {
        when (action) {
            "DUMP" -> dump(graph)

            "REFRESH" -> refresh(graph)

            "TRUST" -> graph.extensionManager.trust(argument)

            "POPULAR" -> popular(graph, argument)

            "INSTALL" -> install(graph, argument)

            // Extensions already read NetworkHelper from Injekt; the debug receiver uses the same instance.
            "FETCH" -> DebugFetchProbe.run(Injekt.get<NetworkHelper>().client, argument.ifEmpty { EXAMPLE_URL })

            "QUICKJS" -> DebugNovelProbe.run(context, argument.ifEmpty { EXAMPLE_URL })

            "NOVEL_SOURCES" -> DebugNovelPlugins.dump(graph)

            "NOVEL_INDEX" -> DebugNovelPlugins.index(graph = graph, url = argument)

            "NOVEL_INSTALL" -> DebugNovelPlugins.install(graph = graph, url = argument, pluginId = id)

            "NOVEL_UNINSTALL" -> DebugNovelPlugins.uninstall(graph = graph, pluginId = argument.ifEmpty { id })

            "NOVEL_BROWSE" -> DebugNovelPlugins.browse(graph = graph, pluginId = argument)

            else -> Log.w(TAG, "unknown action $action")
        }
    }

    private fun dump(graph: AppGraph) {
        val manager = graph.extensionManager

        Log.i(TAG, "installed=${manager.installed.value.size} untrusted=${manager.untrusted.value.size}")
        manager.installed.value.forEach {
            Log.i(TAG, "installed ${it.pkgName} lib=${it.libVersion} sources=${it.sources.size}")
        }

        manager.untrusted.value.forEach { Log.i(TAG, "untrusted ${it.pkgName} signers=${it.signers.size}") }
        val ids =
            manager.installed.value
                .flatMap { it.sources }
                .map { it.id }

        Log.i(TAG, "registry resolves=${ids.count { graph.sourceRegistry.get(it) != null }}/${ids.size}")
        DebugNovelPlugins.dump(graph)
    }

    private suspend fun refresh(graph: AppGraph) {
        val failures = graph.extensionManager.refreshAvailable()

        Log
            .i(
                TAG,
                "available=${graph.extensionManager.available.value.size} failures=${failures.map {
                    it.indexUrl to it.cause.toString()
                }}",
            )
        Log.i(TAG, "repos=${graph.extensionRepoStore.enabledRepos()}")
        Log.i(TAG, "statuses=${graph.extensionManager.statuses.value.size}")
    }

    private suspend fun popular(
        graph: AppGraph,
        pkg: String,
    ) {
        val source =
            graph.extensionManager.installed.value
                .firstOrNull { it.pkgName == pkg }
                ?.run { sources.firstOrNull() }

        if (source == null) {
            Log.w(TAG, "popular: no source in $pkg")
        } else {
            val page = source.getPopularManga(1)
            val first = page.mangas.firstOrNull()?.title ?: "none"

            Log.i(TAG, "popular ${source.name}: ${page.mangas.size} titles, first=$first")
        }
    }

    private suspend fun install(
        graph: AppGraph,
        pkg: String,
    ) {
        val extension =
            graph.extensionManager.available.value
                .firstOrNull { it.pkgName == pkg }

        if (extension == null) {
            val sample =
                graph.extensionManager.available.value
                    .asSequence()
                    .filter { it.lang == "en" && !it.isNsfw }
                    .take(8)
                    .map { it.pkgName }
                    .toList()

            Log.w(TAG, "install: $pkg is not in the available list; some that are: $sample")
        } else {
            graph.extensionInstallCoordinator.install(extension).collect { state ->
                if (state !is InstallState.Downloading) Log.i(TAG, "install $pkg -> $state")
            }
        }
    }

    private companion object {
        const val TAG = "TachiDebug"
        const val EXTRA_PKG = "pkg"
        const val EXTRA_ID = "id"
        const val FAILED = "failed"
        const val EXAMPLE_URL = "https://example.com/"

        @Suppress("InjectDispatcher") // Debug-only receiver created outside the app graph.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
