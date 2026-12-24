package eu.kanade.tachiyomi.core.backup

fun interface BackupSourceNameProvider {
    fun name(sourceId: Long): String?

    /** A restored backup names its sources, installed here or not. */
    fun remember(names: Map<Long, String>) {
        // A provider that keeps no names has nothing to do.
    }
}
