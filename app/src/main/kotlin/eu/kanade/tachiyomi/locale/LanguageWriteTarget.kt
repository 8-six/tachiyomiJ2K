package eu.kanade.tachiyomi.locale

internal interface LanguageWriteTarget {
    fun writePreference(value: String)

    fun writePlatform(platform: PlatformLanguage)

    fun writeLastSynced(value: String)
}
