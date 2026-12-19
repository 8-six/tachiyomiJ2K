package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourcePreferences

/** Records [source] as J2K's last used source, unless incognito mode covers it; Browse and global search open it. */
internal fun Preferences.recordSourceUse(
    source: BrowseSource,
    sources: BrowseSources,
    nowMillis: Long,
) {
    val isIncognito =
        incognitoMode().get() ||
            sources.packageOf(source.id)?.let { pkgName -> pkgName in incognitoExtensions().get() } == true
    val update =
        BrowseSourcePreferences.recordLastUsed(
            lastUsedSources = lastUsedSources().get(),
            sourceId = source.id,
            nowMillis = nowMillis,
            isLocal = source.isLocal,
            isIncognito = isIncognito,
        )

    if (update != null) {
        lastUsedCatalogueSource().set(update.lastSourceId)
        lastUsedSources().set(update.lastUsedSources)
    }
}
