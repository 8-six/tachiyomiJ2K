package eu.kanade.tachiyomi.feature.reader.shared.lut

/** The reader's saved colour LUT. Both calls read or write files: call them off the main thread. */
interface ReaderLutFiles {
    /** The saved LUT, or null when none was saved or the saved file is no longer usable. */
    fun load(): ReaderLut?

    /** Reads the document at [uri] and, only when it is a usable 3D LUT, saves it in place of the current one. */
    fun import(uri: String): ReaderLutImport
}
