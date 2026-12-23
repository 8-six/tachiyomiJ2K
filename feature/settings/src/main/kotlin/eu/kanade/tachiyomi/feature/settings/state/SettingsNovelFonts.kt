package eu.kanade.tachiyomi.feature.settings.state

/** The fonts the novel reader and its sheet share, kept in the app's own storage. */
interface SettingsNovelFonts {
    suspend fun fonts(): List<SettingsNovelFont>

    /** Checks the document at [uri] and copies it, in place of a font of the same name. */
    suspend fun import(uri: String): SettingsNovelFontImport

    /** False when there was no such font. */
    suspend fun delete(name: String): Boolean

    /** For a settings page without a font folder, such as a preview or a test. */
    object None : SettingsNovelFonts {
        override suspend fun fonts(): List<SettingsNovelFont> = emptyList()

        override suspend fun import(uri: String): SettingsNovelFontImport =
            SettingsNovelFontImport(SettingsNovelFontStatus.UNREADABLE)

        override suspend fun delete(name: String): Boolean = false
    }
}
