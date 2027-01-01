package eu.kanade.tachiyomi.data.reader.page

import eu.kanade.tachiyomi.core.download.validFilename

/** J2K's names for saved and shared pages and the pictures folder they go to. */
internal object PageFileNames {
    // J2K keeps the title part short enough that the page numbers and extension still fit a 255-byte name.
    private const val TITLE_BYTES = 225

    /** "Work - Chapter - 3.png", or "Work - Chapter - 3-4.jpg" for two joined pages in reading order. */
    fun fileName(
        workTitle: String,
        chapterTitle: String,
        pageNumbers: List<Int>,
        extension: String,
    ): String =
        validFilename(
            original = listOf(workTitle, chapterTitle).filter(String::isNotBlank).joinToString(" - "),
            maxBytes = TITLE_BYTES,
        ) +
            " - ${pageNumbers.joinToString("-")}.$extension"

    /** Pictures/<app>, or Pictures/<app>/<work> when `create_folder_per_manga` is on, as MediaStore's RELATIVE_PATH. */
    fun picturesFolder(
        picturesDirectory: String,
        appName: String,
        workTitle: String,
        isFolderPerWork: Boolean,
    ): String {
        val base = "$picturesDirectory/$appName"

        return if (isFolderPerWork) "$base/${validFilename(workTitle)}" else base
    }
}
