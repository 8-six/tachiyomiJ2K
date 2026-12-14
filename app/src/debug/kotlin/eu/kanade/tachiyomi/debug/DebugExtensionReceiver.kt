package eu.kanade.tachiyomi.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.extension.InstallState
import eu.kanade.tachiyomi.novel.plugins.NovelPluginException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Prints the extension state to logcat under [TAG]. Actions: `dump`, `refresh`, `trust --es pkg <name>`, `install
 * --es pkg <name>`. Debug builds only.
 */
class DebugExtensionReceiver : BroadcastReceiver() {
    @Suppress("SuspendFunSwallowedCancellation") // Only extension failures are logged; cancellation is not caught.
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val graph = (context.applicationContext as App).graph
        val pkg = intent.getStringExtra(EXTRA_PKG)

        scope.launch {
            try {
                when (intent.action) {
                    "${context.packageName}.DUMP" -> dump(graph)
                    "${context.packageName}.REFRESH" -> refresh(graph)
                    "${context.packageName}.TRUST" -> pkg?.let { graph.extensionManager.trust(it) }
                    "${context.packageName}.POPULAR" -> pkg?.let { popular(graph, it) }
                    "${context.packageName}.INSTALL" -> pkg?.let { install(graph, it) }
                    "${context.packageName}.QUICKJS" -> DebugNovelProbe.run(context, pkg ?: "https://example.com/")
                }
            } catch (e: IOException) {
                Log.e(TAG, FAILED, e)
            } catch (e: IllegalStateException) {
                Log.e(TAG, FAILED, e)
            } catch (e: NovelPluginException) {
                Log.e(TAG, FAILED, e)
            }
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
        const val FAILED = "failed"

        @Suppress("InjectDispatcher") // Debug-only receiver created outside the app graph.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
