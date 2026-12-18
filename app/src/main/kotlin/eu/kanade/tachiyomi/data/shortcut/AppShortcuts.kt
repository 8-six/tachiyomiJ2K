package eu.kanade.tachiyomi.data.shortcut

import android.app.Application
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.ui.main.EXTRA_ENTRY_PATH
import eu.kanade.tachiyomi.ui.main.EXTRA_SOURCE_ID
import eu.kanade.tachiyomi.ui.main.EXTRA_SOURCE_NAME
import eu.kanade.tachiyomi.ui.main.MainActivity

/** Publishes J2K's dynamic shortcuts: works read lately and sources used lately. */
@Inject
@SingleIn(AppScope::class)
class AppShortcuts(
    private val application: Application,
    private val history: HistoryRepository,
    private val preferences: Preferences,
    private val sources: SourceRegistry,
) {
    suspend fun update() {
        val manager = application.getSystemService(ShortcutManager::class.java) ?: return
        val options =
            ShortcutOptions(
                isSeriesShown = preferences.showSeriesInShortcuts().get(),
                isSourcesShown = preferences.showSourcesInShortcuts().get(),
            )

        if (!options.isSeriesShown && !options.isSourcesShown) {
            manager.removeAllDynamicShortcuts()

            return
        }

        val maxCount = manager.maxShortcutCountPerActivity
        val works =
            if (options.isSeriesShown) {
                history.getRecentHistory(limit = maxCount * HISTORY_ROWS_PER_SHORTCUT).map { entry ->
                    ShortcutTarget.Work(key = entry.workKey, title = entry.workTitle, usedAt = entry.lastRead)
                }
            } else {
                emptyList()
            }

        val recentSources =
            parseLastUsedSources(preferences.lastUsedSources().get()).mapNotNull { (sourceId, usedAt) ->
                sources.get(sourceId)?.let { source ->
                    ShortcutTarget.Source(sourceId = sourceId, name = source.name, usedAt = usedAt)
                }
            }

        manager.dynamicShortcuts =
            shortcutTargets(options = options, works = works, sources = recentSources, maxCount = maxCount)
                .map(::shortcutInfo)
    }

    private fun shortcutInfo(target: ShortcutTarget): ShortcutInfo {
        val link = target.deepLink()
        val intent =
            Intent(application, MainActivity::class.java)
                .setAction(link.action)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        link.sourceId?.let { sourceId -> intent.putExtra(EXTRA_SOURCE_ID, sourceId) }
        link.sourceName?.let { name -> intent.putExtra(EXTRA_SOURCE_NAME, name) }
        link.entryPath?.let { path -> intent.putExtra(EXTRA_ENTRY_PATH, path) }

        val icon =
            when (target) {
                is ShortcutTarget.Work -> R.drawable.ic_library_outline_24dp
                is ShortcutTarget.Source -> R.drawable.ic_browse_outline_24dp
            }

        val label = target.label.ifBlank { application.getString(R.string.library) }

        return ShortcutInfo
            .Builder(application, target.id)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(Icon.createWithResource(application, icon))
            .setIntent(intent)
            .build()
    }

    private companion object {
        // History holds a row per chapter read, so a few more rows than shortcuts leave room for repeats.
        const val HISTORY_ROWS_PER_SHORTCUT = 3
    }
}
