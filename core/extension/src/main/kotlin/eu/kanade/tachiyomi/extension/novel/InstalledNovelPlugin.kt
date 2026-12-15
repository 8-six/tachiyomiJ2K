package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta

/** An installed LNReader plugin: its index entry and the metadata read from its code at install time. */
data class InstalledNovelPlugin(
    val entry: NovelPluginEntry,
    val meta: NovelPluginMeta,
) {
    val id: String get() = entry.id
}
