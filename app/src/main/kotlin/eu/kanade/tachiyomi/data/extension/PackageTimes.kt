package eu.kanade.tachiyomi.data.extension

/** When the system installed and last updated an extension package, in epoch milliseconds. */
data class PackageTimes(
    val installedAt: Long = 0L,
    val updatedAt: Long = 0L,
)
