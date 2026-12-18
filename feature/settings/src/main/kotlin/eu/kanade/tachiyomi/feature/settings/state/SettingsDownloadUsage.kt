package eu.kanade.tachiyomi.feature.settings.state

/** The bytes the downloads folder uses. The app answers it from its download storage, off the main thread. */
fun interface SettingsDownloadUsage {
    suspend fun totalBytes(): Long
}
