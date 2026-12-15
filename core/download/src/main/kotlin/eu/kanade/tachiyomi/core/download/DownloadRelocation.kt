package eu.kanade.tachiyomi.core.download

data class DownloadRelocation(
    val reassociated: Int = 0,
    val existing: Int = 0,
    val missing: Int = 0,
    val failed: Int = 0,
)
