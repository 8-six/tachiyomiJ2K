package eu.kanade.tachiyomi.core.backup

data class BackupIgnoredItem(
    val location: String,
    val reason: String,
)
