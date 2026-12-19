package eu.kanade.tachiyomi.feature.settings.state

/** Imports the `.cube` document at a picked uri as the reader's colour LUT, as the reader sheet does. */
fun interface SettingsLutImporter {
    /** The document's name once it was saved as the LUT, or null when it is not a usable LUT. */
    suspend fun import(uri: String): String?
}
