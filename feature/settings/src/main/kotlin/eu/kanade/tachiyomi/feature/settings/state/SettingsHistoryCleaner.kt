package eu.kanade.tachiyomi.feature.settings.state

/** Forgets what was read and when, in every work. The app answers it from its history repository. */
fun interface SettingsHistoryCleaner {
    suspend fun clear()
}
