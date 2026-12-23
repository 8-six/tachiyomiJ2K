package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

internal class FakeExtensionsCatalog(
    initial: List<ExtensionInfo>,
) : ExtensionsCatalog {
    val list = MutableStateFlow(initial)
    val installed = mutableListOf<String>()
    val trusted = mutableListOf<String>()
    val uninstalled = mutableListOf<String>()
    var steps: List<InstallStep> = listOf(InstallStep.DOWNLOADING, InstallStep.INSTALLING, InstallStep.INSTALLED)
    var failedRepositories = 0
    var isTrustFailing = false
    var isInstallThrowing = false
    var isUninstallFailing = false
    var refreshes = 0

    // While set, reading the repositories waits for it.
    var refreshGate: CompletableDeferred<Unit>? = null

    // Installs of these ids stay at their first step until they are cancelled.
    var stuck: Set<String> = emptySet()
    val cancelled = mutableListOf<String>()

    var running: Set<String> = emptySet()
    val stopped = mutableListOf<String>()

    override val extensions: Flow<List<ExtensionInfo>> = list

    override fun runningInstalls(): Set<String> = running

    override fun cancelInstall(id: String) {
        stopped += id
    }

    override fun install(id: String): Flow<InstallStep> =
        flow {
            installed += id

            if (isInstallThrowing) error("no network")

            if (id in stuck) {
                emit(InstallStep.DOWNLOADING)

                try {
                    awaitCancellation()
                } finally {
                    cancelled += id
                }
            }

            steps.forEach { step -> emit(step) }
        }

    override suspend fun trust(id: String) {
        if (isTrustFailing) error("signature changed")
        trusted += id
    }

    override suspend fun refresh(): Int {
        refreshes++
        refreshGate?.await()

        return failedRepositories
    }

    override suspend fun uninstall(id: String) {
        if (isUninstallFailing) error("package busy")
        uninstalled += id
        list.value = list.value.filterNot { extension -> extension.id == id }
    }
}
