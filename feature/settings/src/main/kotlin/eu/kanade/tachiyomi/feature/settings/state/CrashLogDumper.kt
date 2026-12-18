package eu.kanade.tachiyomi.feature.settings.state

/** J2K's Dump crash logs: device info and the app's error log in one file the user can share. */
fun interface CrashLogDumper {
    /** Writes the file and returns the content URI to share it by, or null when the log could not be written. */
    suspend fun dump(): String?
}
