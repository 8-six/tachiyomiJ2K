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
import eu.kanade.tachiyomi.di.DefaultDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.ui.main.toShortcutIntent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Publishes J2K's dynamic shortcuts: works read lately, with their covers, and sources used lately. */
@Inject
@SingleIn(AppScope::class)
class AppShortcuts(
    private val application: Application,
    private val history: HistoryRepository,
    private val preferences: Preferences,
    private val sources: SourceRegistry,
    private val covers: ShortcutCovers,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) {
    // The launcher is asked over binder and covers become icons, which is not work for the frames of a starting app.
    suspend fun update() {
        withContext(defaultDispatcher) { publish() }
    }

    private suspend fun publish() {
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
                .map { target -> shortcutInfo(target = target, manager = manager) }
    }

    private suspend fun shortcutInfo(
        target: ShortcutTarget,
        manager: ShortcutManager,
    ): ShortcutInfo {
        val intent =
            target
                .deepLink()
                .toShortcutIntent(application)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        val icon =
            when (target) {
                is ShortcutTarget.Work -> {
                    covers.icon(key = target.key, maxWidth = manager.iconMaxWidth, maxHeight = manager.iconMaxHeight)
                        ?: Icon.createWithResource(application, R.drawable.ic_library_outline_24dp)
                }

                is ShortcutTarget.Source -> {
                    Icon.createWithResource(application, R.drawable.ic_browse_outline_24dp)
                }
            }

        val label = target.label.ifBlank { application.getString(R.string.library) }

        return ShortcutInfo
            .Builder(application, target.id)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(icon)
            .setIntent(intent)
            .build()
    }

    private companion object {
        // History holds a row per chapter read, so a few more rows than shortcuts leave room for repeats.
        const val HISTORY_ROWS_PER_SHORTCUT = 3
    }
}
