package eu.kanade.tachiyomi.ui.extension

import android.content.pm.PackageInstaller
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.extension.ExtensionInstallerJob
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.extension.model.InstalledExtensionsOrder
import eu.kanade.tachiyomi.extension.model.NOVEL_PLUGIN_PREFIX
import eu.kanade.tachiyomi.extension.model.isNovelPlugin
import eu.kanade.tachiyomi.extension.model.novelPluginId
import eu.kanade.tachiyomi.extension.util.ExtensionLoader
import eu.kanade.tachiyomi.novel.plugin.NovelPluginManager
import eu.kanade.tachiyomi.ui.migration.BaseMigrationPresenter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uy.kohesive.injekt.injectLazy

typealias ExtensionTuple =
    Triple<List<Extension.Installed>, List<Extension.Untrusted>, List<Extension.Available>>
typealias ExtensionIntallInfo = Pair<InstallStep, PackageInstaller.SessionInfo?>

/**
 * Presenter of [ExtensionBottomSheet].
 */
class ExtensionBottomPresenter : BaseMigrationPresenter<ExtensionBottomSheet>() {
    private var extensions = emptyList<ExtensionItem>()

    private var currentDownloads = hashMapOf<String, ExtensionIntallInfo>()

    private var firstLoad = true

    // 8SIX: LNReader plugins are listed with the extensions
    private val novelPlugins: NovelPluginManager by injectLazy()

    private fun currentTuple(): ExtensionTuple =
        Triple(
            extensionManager.installedExtensionsFlow.value + novelPlugins.installedAsExtensions(),
            extensionManager.untrustedExtensionsFlow.value,
            extensionManager.availableExtensionsFlow.value + novelPlugins.availableAsExtensions(),
        )

    override fun onCreate() {
        super.onCreate()
        presenterScope.launch {
            val extensionJob =
                async {
                    listOf(
                        async { extensionManager.findAvailableExtensions() },
                        async { runCatching { novelPlugins.findAvailable() } },
                    ).awaitAll()
                    extensions =
                        toItems(
                            currentTuple(),
                        )
                    withContext(Dispatchers.Main) { view?.setExtensions(extensions, false) }
                }
            val migrationJob = async { firstTimeMigration() }
            listOf(migrationJob, extensionJob).awaitAll()
        }
        presenterScope.launch {
            novelPlugins.installedFlow.drop(1).collect {
                extensions = toItems(currentTuple())
                withContext(NonCancellable + Dispatchers.Main) { view?.setExtensions(extensions) }
            }
        }
        presenterScope.launch {
            extensionManager.downloadSharedFlow
                .collect {
                    if (it.first.startsWith("Finished") || it.first.startsWith("Uninstalled")) {
                        if (it.first.startsWith("Finished")) {
                            firstLoad = true
                            currentDownloads.clear()
                        }
                        extensions =
                            toItems(
                                currentTuple(),
                            )
                        withContext(NonCancellable + Dispatchers.Main) { view?.setExtensions(extensions) }
                        return@collect
                    }
                    val extension =
                        extensions.find { item ->
                            it.first == item.extension.pkgName
                        } ?: return@collect
                    when (it.second.first) {
                        InstallStep.Installed, InstallStep.Error -> {
                            currentDownloads.remove(extension.extension.pkgName)
                        }
                        else -> {
                            currentDownloads[extension.extension.pkgName] = it.second
                        }
                    }
                    val item = updateInstallStep(extension.extension, it.second.first, it.second.second)
                    if (item != null) {
                        withContext(NonCancellable + Dispatchers.Main) { view?.downloadUpdate(item) }
                    }
                }
        }
    }

    fun refreshExtensions() {
        presenterScope.launch {
            extensions =
                toItems(
                    currentTuple(),
                )
            withContext(Dispatchers.Main) { view?.setExtensions(extensions, false) }
        }
    }

    @Synchronized
    private fun toItems(tuple: ExtensionTuple): List<ExtensionItem> {
        val context = view?.context ?: return emptyList()
        val activeLangs = preferences.enabledLanguages().get()
        val showNsfwSources = preferences.showNsfwSources().get()

        val (installed, untrusted, available) = tuple

        val items = mutableListOf<ExtensionItem>()

        if (firstLoad) {
            val listOfExtensions = installed + untrusted + available
            listOfExtensions.forEach {
                val installInfo = extensionManager.getInstallInfo(it.pkgName) ?: return@forEach
                currentDownloads[it.pkgName] = installInfo
            }
            firstLoad = false
        }

        val updatesSorted = installed.filter { it.hasUpdate && (showNsfwSources || !it.isNsfw) }.sortedBy { it.name }
        val sortOrder = InstalledExtensionsOrder.fromPreference(preferences)
        // 8SIX -->
        // The sort key is read once per extension: in the comparator, the install/update date (a file
        // stat or a package manager call) was read again on every comparison, thousands of times
        val installedFiltered = installed.filter { !it.hasUpdate && (showNsfwSources || !it.isNsfw) }
        val sortKeys: Map<String, Comparable<*>> =
            installedFiltered.associate {
                it.pkgName to
                    when (sortOrder) {
                        InstalledExtensionsOrder.Name -> it.name
                        InstalledExtensionsOrder.RecentlyUpdated -> Long.MAX_VALUE - ExtensionLoader.extensionUpdateDate(context, it)
                        InstalledExtensionsOrder.RecentlyInstalled -> Long.MAX_VALUE - ExtensionLoader.extensionInstallDate(context, it)
                        InstalledExtensionsOrder.Language -> it.lang
                    }
            }
        val installedSorted =
            installedFiltered.sortedWith(
                compareBy(
                    { !it.isObsolete },
                    { sortKeys[it.pkgName] },
                    { it.name },
                ),
            )
        // 8SIX <--
        val untrustedSorted = untrusted.sortedBy { it.name }
        val installedPkgs = installed.mapTo(HashSet()) { it.pkgName }
        val untrustedPkgs = untrusted.mapTo(HashSet()) { it.pkgName }
        val availableSorted =
            available
                // Filter out already installed extensions and disabled languages
                .filter { avail ->
                    // 8SIX: set lookups instead of a scan of every installed extension per available one
                    avail.pkgName !in installedPkgs &&
                        avail.pkgName !in untrustedPkgs &&
                        (avail.lang in activeLangs) &&
                        (showNsfwSources || !avail.isNsfw)
                }.sortedBy { it.name }

        if (updatesSorted.isNotEmpty()) {
            val header =
                ExtensionGroupItem(
                    context.resources.getQuantityString(
                        R.plurals._updates_pending,
                        updatesSorted.size,
                        updatesSorted.size,
                    ),
                    updatesSorted.size,
                    items.count { it.extension.pkgName in currentDownloads.keys } != updatesSorted.size,
                )
            items +=
                updatesSorted.map { extension ->
                    ExtensionItem(extension, header, currentDownloads[extension.pkgName])
                }
        }
        if (installedSorted.isNotEmpty() || untrustedSorted.isNotEmpty()) {
            val header =
                ExtensionGroupItem(
                    context.getString(R.string.installed),
                    installedSorted.size + untrustedSorted.size,
                    installedSorting = preferences.installedExtensionsOrder().get(),
                )
            items +=
                installedSorted.map { extension ->
                    ExtensionItem(extension, header, currentDownloads[extension.pkgName])
                }
            items +=
                untrustedSorted.map { extension ->
                    ExtensionItem(extension, header)
                }
        }
        if (availableSorted.isNotEmpty()) {
            val availableGroupedByLang =
                // 8SIX: one display name per language, not one per extension
                availableSorted
                    .map { it.lang }
                    .distinct()
                    .associateWith { LocaleHelper.getSourceDisplayName(it, context) }
                    .let { names -> availableSorted.groupBy { names[it.lang] ?: it.lang } }
                    .toSortedMap()

            availableGroupedByLang
                .forEach {
                    val header = ExtensionGroupItem(it.key, it.value.size)
                    items +=
                        it.value.map { extension ->
                            ExtensionItem(extension, header, currentDownloads[extension.pkgName])
                        }
                }
        }

        this.extensions = items
        return items
    }

    fun getExtensionUpdateCount(): Int = preferences.extensionUpdatesCount().get()

    @Synchronized
    private fun updateInstallStep(
        extension: Extension,
        state: InstallStep?,
        session: PackageInstaller.SessionInfo?,
    ): ExtensionItem? {
        val extensions = extensions.toMutableList()
        val position = extensions.indexOfFirst { it.extension.pkgName == extension.pkgName }

        return if (position != -1) {
            val item =
                extensions[position].copy(
                    installStep = state,
                    session = session,
                )
            extensions[position] = item

            this.extensions = extensions
            item
        } else {
            null
        }
    }

    fun cancelExtensionInstall(extItem: ExtensionItem) {
        val sessionId = extItem.session?.sessionId ?: return
        extensionManager.cancelInstallation(sessionId)
    }

    fun installExtension(extension: Extension.Available) {
        val context = view?.context
        if (context?.isOnline() == false) {
            context.toast(R.string.no_network_connection)
            return
        }
        if (extension.isNovelPlugin) {
            installNovelPlugin(extension)
            return
        }
        presenterScope.launch {
            extensionManager
                .installExtension(
                    ExtensionManager.ExtensionInfo(extension),
                    presenterScope,
                ).collect {
                    when (it.first) {
                        InstallStep.Installed, InstallStep.Error -> {
                            currentDownloads.remove(extension.pkgName)
                        }
                        else -> {
                            currentDownloads[extension.pkgName] = it
                        }
                    }
                    val item = updateInstallStep(extension, it.first, it.second)
                    if (item != null) {
                        withContext(NonCancellable + Dispatchers.Main) { view?.downloadUpdate(item) }
                    }
                }
        }
    }

    /** Plugins install in-process: download, check that the code loads, save. */
    private fun installNovelPlugin(extension: Extension) {
        val entry = novelPlugins.availableEntry(extension.novelPluginId) ?: return
        presenterScope.launch {
            setNovelPluginStep(extension, InstallStep.Installing)
            val result = runCatching { novelPlugins.install(entry) }
            setNovelPluginStep(extension, if (result.isSuccess) InstallStep.Installed else InstallStep.Error)
            result.exceptionOrNull()?.let { error ->
                withContext(Dispatchers.Main) { view?.context?.toast(error.message ?: error.javaClass.simpleName) }
            }
        }
    }

    private suspend fun setNovelPluginStep(
        extension: Extension,
        step: InstallStep,
    ) {
        if (step == InstallStep.Installed || step == InstallStep.Error) {
            currentDownloads.remove(extension.pkgName)
        } else {
            currentDownloads[extension.pkgName] = step to null
        }
        val item = updateInstallStep(extension, step, null) ?: return
        withContext(NonCancellable + Dispatchers.Main) { view?.downloadUpdate(item) }
    }

    fun updateExtension(extension: Extension.Installed) {
        if (extension.isNovelPlugin) {
            installNovelPlugin(extension)
            return
        }
        val availableExt =
            extensionManager.availableExtensionsFlow.value.find { it.pkgName == extension.pkgName } ?: return
        installExtension(availableExt)
    }

    fun updateAllPendingExtensions() {
        updateExtensions(extensionManager.installedExtensionsFlow.value.filter { it.hasUpdate })
    }

    fun updateExtensions(all: List<Extension.Installed>) {
        val (plugins, extensions) = all.partition { it.isNovelPlugin }
        plugins.forEach(::installNovelPlugin)
        if (extensions.isEmpty()) return
        val context = view?.context ?: return
        extensions.forEach {
            val pkgName = it.pkgName
            currentDownloads[pkgName] = InstallStep.Pending to null
            val item = updateInstallStep(it, InstallStep.Pending, null) ?: return@forEach
            view?.downloadUpdate(item)
        }
        ExtensionInstallerJob.start(
            context,
            extensions.mapNotNull { extension ->
                extensionManager.availableExtensionsFlow.value.find { it.pkgName == extension.pkgName }
            },
        )
    }

    fun uninstallExtension(pkgName: String) {
        if (pkgName.startsWith(NOVEL_PLUGIN_PREFIX)) {
            presenterScope.launch { novelPlugins.uninstall(pkgName.removePrefix(NOVEL_PLUGIN_PREFIX)) }
            return
        }
        extensionManager.uninstallExtension(pkgName)
    }

    fun findAvailableExtensions() {
        presenterScope.launch {
            extensionManager.findAvailableExtensions()
        }
        presenterScope.launch {
            runCatching { novelPlugins.findAvailable() }
            refreshExtensions()
        }
    }

    fun trustExtension(
        pkgName: String,
        versionCode: Long,
        signatureHash: String,
    ) {
        extensionManager.trust(pkgName, versionCode, signatureHash)
    }
}
