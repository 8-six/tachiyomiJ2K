package eu.kanade.tachiyomi.core.data.migration

data class MigrationDownloadRelocation(
    val reassociated: Int = 0,
    val existing: Int = 0,
    val missing: Int = 0,
    val failed: Int = 0,
) {
    val reassociatedOrExisting: Int
        get() = reassociated + existing
}
