package eu.kanade.tachiyomi.data.shortcut

import eu.kanade.tachiyomi.ui.main.DeepLinkIntent
import eu.kanade.tachiyomi.ui.main.SHORTCUT_MANGA_BACK
import eu.kanade.tachiyomi.ui.main.SHORTCUT_SOURCE

/**
 * J2K's list: the recent works and the recent sources, newest first, cut to what the launcher holds. Each work
 * appears once, at its latest read.
 */
fun shortcutTargets(
    options: ShortcutOptions,
    works: List<ShortcutTarget.Work>,
    sources: List<ShortcutTarget.Source>,
    maxCount: Int,
): List<ShortcutTarget> {
    val recentWorks =
        if (options.isSeriesShown) {
            works
                .asSequence()
                .sortedByDescending(ShortcutTarget.Work::usedAt)
                .distinctBy(ShortcutTarget.Work::key)
                .take(maxCount)
                .toList()
        } else {
            emptyList()
        }

    val recentSources = if (options.isSourcesShown) sources.distinctBy(ShortcutTarget.Source::sourceId) else emptyList()

    return (recentWorks + recentSources)
        .sortedByDescending(ShortcutTarget::usedAt)
        .take(maxCount.coerceAtLeast(0))
}

/** J2K keeps the last used sources as "sourceId:usedAt" strings; a malformed one is skipped. */
fun parseLastUsedSources(values: Set<String>): List<Pair<Long, Long>> =
    values.mapNotNull { value ->
        val parts = value.split(":")
        val sourceId = parts.getOrNull(0)?.toLongOrNull()
        val usedAt = parts.getOrNull(1)?.toLongOrNull()

        if (sourceId != null && usedAt != null) sourceId to usedAt else null
    }

/** The intent a shortcut sends, which [eu.kanade.tachiyomi.ui.main.requestFor] maps back to its screen. */
fun ShortcutTarget.deepLink(): DeepLinkIntent =
    when (this) {
        is ShortcutTarget.Work -> {
            DeepLinkIntent(action = SHORTCUT_MANGA_BACK, sourceId = key.sourceId, entryPath = key.path)
        }

        is ShortcutTarget.Source -> {
            DeepLinkIntent(action = SHORTCUT_SOURCE, sourceId = sourceId, sourceName = name)
        }
    }
