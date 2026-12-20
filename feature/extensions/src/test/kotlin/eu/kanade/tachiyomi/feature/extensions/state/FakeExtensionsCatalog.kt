package eu.kanade.tachiyomi.feature.extensions.state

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

    override val extensions: Flow<List<ExtensionInfo>> = list

    override fun install(id: String): Flow<InstallStep> =
        flow {
            installed += id

            if (isInstallThrowing) error("no network")
            steps.forEach { step -> emit(step) }
        }

    override suspend fun trust(id: String) {
        if (isTrustFailing) error("signature changed")
        trusted += id
    }

    override suspend fun refresh(): Int {
        refreshes++

        return failedRepositories
    }

    override suspend fun uninstall(id: String) {
        if (isUninstallFailing) error("package busy")
        uninstalled += id
        list.value = list.value.filterNot { extension -> extension.id == id }
    }
}
