@file:Suppress("MissingUseCall") // The pages are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.File

/** How a chapter is stored. */
sealed interface LocalFormat {
    val file: File

    data class Directory(
        override val file: File,
    ) : LocalFormat

    data class Zip(
        override val file: File,
    ) : LocalFormat

    data class Rar(
        override val file: File,
    ) : LocalFormat

    data class Epub(
        override val file: File,
    ) : LocalFormat

    /** The pages of the chapter file, or null when the file cannot be read. The caller closes them. */
    fun openPages(): ChapterPages? =
        when (this) {
            is Directory -> DirectoryPages(file)
            is Zip -> ZipPages.open(file)
            is Rar -> RarPages.open(file)
            is Epub -> EpubBook.open(file)?.let(::EpubPages)
        }

    companion object {
        private val ZIP_EXTENSIONS = setOf("zip", "cbz")

        private val RAR_EXTENSIONS = setOf("rar", "cbr")

        /** The format of [file], or null when it is not a folder, ZIP, CBZ, RAR, CBR or EPUB. */
        fun detect(file: File): LocalFormat? =
            when {
                file.isDirectory -> Directory(file)
                file.extension.lowercase() in ZIP_EXTENSIONS -> Zip(file)
                file.extension.lowercase() in RAR_EXTENSIONS -> Rar(file)
                file.extension.equals("epub", ignoreCase = true) -> Epub(file)
                else -> null
            }
    }
}
