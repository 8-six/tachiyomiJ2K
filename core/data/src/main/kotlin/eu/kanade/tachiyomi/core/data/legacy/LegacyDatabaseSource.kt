package eu.kanade.tachiyomi.core.data.legacy

fun interface LegacyDatabaseSource {
    /** Returns null when `tachiyomi.db` does not exist. */
    fun openReadOnly(): LegacyDatabaseReader?
}
