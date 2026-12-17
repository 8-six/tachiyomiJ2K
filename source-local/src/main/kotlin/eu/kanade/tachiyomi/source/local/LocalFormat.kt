@file:Suppress("MissingUseCall") // The pages are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.File

/** How a chapter is stored. Archives in a picked folder are read through [LocalFile.asDiskFile]. */
sealed interface LocalFormat {
    val file: LocalFile

    data class Directory(
        override val file: LocalFile,
    ) : LocalFormat {
        constructor(file: File) : this(DiskFile(file))
    }

    data class Zip(
        override val file: LocalFile,
    ) : LocalFormat {
        constructor(file: File) : this(DiskFile(file))
    }

    data class Rar(
        override val file: LocalFile,
    ) : LocalFormat {
        constructor(file: File) : this(DiskFile(file))
    }

    data class Epub(
        override val file: LocalFile,
    ) : LocalFormat {
        constructor(file: File) : this(DiskFile(file))
    }

    /** The pages of the chapter file, or null when the file cannot be read. The caller closes them. */
    fun openPages(): ChapterPages? =
        when (this) {
            is Directory -> DirectoryPages(file)
            is Zip -> file.asDiskFile()?.let(ZipPages::open)
            is Rar -> file.asDiskFile()?.let(RarPages::open)
            is Epub -> file.asDiskFile()?.let { EpubBook.open(it) }?.let(::EpubPages)
        }

    companion object {
        private val ZIP_EXTENSIONS = setOf("zip", "cbz")

        private val RAR_EXTENSIONS = setOf("rar", "cbr")

        /** The format of [file], or null when it is not a folder, ZIP, CBZ, RAR, CBR or EPUB. */
        fun detect(file: File): LocalFormat? = detect(DiskFile(file))

        /** The format of [file], or null when it is not a folder, ZIP, CBZ, RAR, CBR or EPUB. */
        fun detect(file: LocalFile): LocalFormat? =
            when {
                file.isDirectory -> Directory(file)
                file.extension.lowercase() in ZIP_EXTENSIONS -> Zip(file)
                file.extension.lowercase() in RAR_EXTENSIONS -> Rar(file)
                file.extension.equals("epub", ignoreCase = true) -> Epub(file)
                else -> null
            }
    }
}
