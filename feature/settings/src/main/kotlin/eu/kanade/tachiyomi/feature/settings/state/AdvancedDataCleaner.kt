package eu.kanade.tachiyomi.feature.settings.state

/** J2K's Clear cookies and cover cleanup of Settings > Advanced. */
interface AdvancedDataCleaner {
    /** Removes every cookie the app's network client holds. */
    suspend fun clearCookies()

    /** Deletes the cached cover images; the custom covers stay. */
    suspend fun clearCoverCache()
}
