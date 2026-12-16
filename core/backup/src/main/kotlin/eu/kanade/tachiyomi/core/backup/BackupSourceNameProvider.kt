package eu.kanade.tachiyomi.core.backup

fun interface BackupSourceNameProvider {
    fun name(sourceId: Long): String?
}
