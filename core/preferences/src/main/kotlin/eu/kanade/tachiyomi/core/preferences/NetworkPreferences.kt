package eu.kanade.tachiyomi.core.preferences

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
interface NetworkPreferences {
    fun dohProvider(): Preference<Int>

    fun defaultUserAgent(): Preference<String>

    fun flareSolverrEnabled(): Preference<Boolean>

    fun flareSolverrUrl(): Preference<String>

    fun flareSolverrTimeout(): Preference<Int>

    fun sourceCategories(): Preference<String>

    fun globalSearchSourceCategory(): Preference<String>

    fun browseSourceCategory(): Preference<String>
}
