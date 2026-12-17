package eu.kanade.tachiyomi.core.track

/**
 * The settings of an installed source, which the app reads from the source's own preferences. Enhanced
 * trackers such as Kavita and Suwayomi take their server address and credentials from there, as J2K did.
 */
fun interface EnhancedSourceSettings {
    /** The string setting [key] of the source [sourceId], or null when the source or the setting is missing. */
    fun string(
        sourceId: Long,
        key: String,
    ): String?
}
