package eu.kanade.tachiyomi.data.shortcut

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One dynamic launcher shortcut, as J2K offers them: a work read lately or a source used lately. */
sealed interface ShortcutTarget {
    val id: String
    val label: String
    val usedAt: Long

    data class Work(
        val key: WorkKey,
        val title: String,
        override val usedAt: Long,
    ) : ShortcutTarget {
        override val id: String get() = "Manga-${key.sourceId}-${key.path}"
        override val label: String get() = title
    }

    data class Source(
        val sourceId: Long,
        val name: String,
        override val usedAt: Long,
    ) : ShortcutTarget {
        override val id: String get() = "Source-$sourceId"
        override val label: String get() = name
    }
}
