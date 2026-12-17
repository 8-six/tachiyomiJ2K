package eu.kanade.tachiyomi.core.data

/** What a bulk edit replaced in each changed work, so it can be undone. */
data class WorkEditSnapshot(
    val works: List<WorkEditBackup> = emptyList(),
)
