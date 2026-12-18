package eu.kanade.tachiyomi.data.reader.page

/** Where saved pages go; MediaStore in the app, a recording fake in tests. */
internal fun interface PageGallery {
    /** Writes [file] under [folder], a path relative to the shared storage root. False when it cannot be written. */
    fun save(
        file: PageFile,
        folder: String,
    ): Boolean
}
