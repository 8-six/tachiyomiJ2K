package eu.kanade.tachiyomi.core.download

data class StorageEntry(
    val name: String,
    val isDirectory: Boolean,
    val size: Long = 0L,
)
