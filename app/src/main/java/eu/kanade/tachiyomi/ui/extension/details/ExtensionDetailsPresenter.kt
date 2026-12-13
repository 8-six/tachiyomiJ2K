package eu.kanade.tachiyomi.ui.extension.details

import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.NOVEL_PLUGIN_PREFIX
import eu.kanade.tachiyomi.extension.model.isNovelPlugin
import eu.kanade.tachiyomi.extension.model.novelPluginId
import eu.kanade.tachiyomi.novel.plugin.NovelPluginManager
import eu.kanade.tachiyomi.ui.base.presenter.BaseCoroutinePresenter
import eu.kanade.tachiyomi.util.system.launchUI
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

class ExtensionDetailsPresenter(
    val pkgName: String,
    private val extensionManager: ExtensionManager = Injekt.get(),
) : BaseCoroutinePresenter<ExtensionDetailsController>() {
    // 8SIX: or an LNReader plugin, shaped as an extension
    private val novelPlugins: NovelPluginManager = Injekt.get()

    val extension =
        extensionManager.installedExtensionsFlow.value.find { it.pkgName == pkgName }
            ?: novelPlugins.installedAsExtensions().find { it.pkgName == pkgName }

    override fun onCreate() {
        super.onCreate()
        bindToUninstalledExtension()
    }

    private fun bindToUninstalledExtension() {
        if (pkgName.startsWith(NOVEL_PLUGIN_PREFIX)) {
            novelPlugins.installedFlow
                .drop(1)
                .onEach { plugins ->
                    if (plugins.none { NOVEL_PLUGIN_PREFIX + it.id == pkgName }) presenterScope.launchUI { view?.onExtensionUninstalled() }
                }.launchIn(presenterScope)
            return
        }
        extensionManager.installedExtensionsFlow
            .drop(1)
            .onEach { extensions ->
                extensions.filter { it.pkgName == pkgName }
                presenterScope.launchUI { view?.onExtensionUninstalled() }
            }.launchIn(presenterScope)
    }

    fun uninstallExtension() {
        val extension = extension ?: return
        if (extension.isNovelPlugin) {
            presenterScope.launch { novelPlugins.uninstall(extension.novelPluginId) }
            return
        }
        extensionManager.uninstallExtension(extension.pkgName)
    }
}
