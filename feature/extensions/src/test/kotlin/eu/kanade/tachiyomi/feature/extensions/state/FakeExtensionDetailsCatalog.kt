package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeExtensionDetailsCatalog(
    initial: ExtensionDetails?,
) : ExtensionDetailsCatalog {
    val current = MutableStateFlow(initial)
    val uninstalled = mutableListOf<String>()
    val appInfos = mutableListOf<String>()
    val toggles = mutableListOf<Pair<Long, Boolean>>()
    val bulkToggles = mutableListOf<Pair<List<Long>, Boolean>>()
    val clearedUrls = mutableListOf<List<String>>()
    val openedUrls = mutableListOf<String>()
    var cookieCount = 0
    var isClearCookiesFailing = false
    var isUninstallFailing = false

    override fun details(id: String): Flow<ExtensionDetails?> = current

    override suspend fun uninstall(id: String) {
        if (isUninstallFailing) error("package busy")
        uninstalled += id
        current.value = null
    }

    override fun openAppInfo(id: String) {
        appInfos += id
    }

    override suspend fun setSourceEnabled(
        sourceId: Long,
        isEnabled: Boolean,
    ) {
        toggles += sourceId to isEnabled
    }

    override suspend fun setSourcesEnabled(
        sourceIds: Collection<Long>,
        isEnabled: Boolean,
    ) {
        bulkToggles += sourceIds.toList() to isEnabled
    }

    override suspend fun clearCookies(urls: List<String>): Int {
        if (isClearCookiesFailing) error("cookie jar busy")
        clearedUrls += urls

        return cookieCount
    }

    override fun openUrl(url: String) {
        openedUrls += url
    }
}
