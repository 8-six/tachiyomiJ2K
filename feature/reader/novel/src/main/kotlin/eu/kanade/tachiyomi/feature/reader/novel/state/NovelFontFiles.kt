package eu.kanade.tachiyomi.feature.reader.novel.state

/** The fonts the user imported for the novel reader. Every call touches files, so call them off the UI thread. */
interface NovelFontFiles {
    /** The imported fonts, sorted by their shown name. */
    fun fonts(): List<NovelImportedFont>

    /** Copies the document at [uri] into the font folder when it is a usable font, in place of one of the same name. */
    fun import(uri: String): NovelFontImport

    /** Removes the imported font [name]; false when there was no such font. */
    fun delete(name: String): Boolean
}
