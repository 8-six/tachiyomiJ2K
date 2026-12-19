package eu.kanade.tachiyomi.domain.browse.local

/** What a file in a Local folder is, by name, with the rules of `:source-local`. */
enum class LocalEntryKind {
    DIRECTORY,
    ZIP,
    RAR,
    EPUB,
    IMAGE,
    COVER,
    DETAILS,
    ;

    companion object {
        private val ZIP_EXTENSIONS = setOf("zip", "cbz")

        private val RAR_EXTENSIONS = setOf("rar", "cbr")

        // `ImageFiles.IMAGE_EXTENSIONS` of `:source-local`.
        private val IMAGE_EXTENSIONS =
            setOf("jpg", "jpeg", "png", "gif", "webp", "avif", "heif", "heic", "jxl", "jp2", "bmp")

        private const val EPUB_EXTENSION = "epub"

        private const val DETAILS_EXTENSION = "json"

        private const val COMIC_INFO_NAME = "ComicInfo.xml"

        // `LocalCovers` matches the base name case-sensitively, so "Cover.jpg" is a plain image there too.
        private const val COVER_NAME = "cover"

        /** Null for hidden dot-files and folders and for files Local ignores. */
        fun detect(
            name: String,
            isDirectory: Boolean,
        ): LocalEntryKind? {
            val extension = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()

            return when {
                name.startsWith('.') -> null
                isDirectory -> DIRECTORY
                extension in ZIP_EXTENSIONS -> ZIP
                extension in RAR_EXTENSIONS -> RAR
                extension == EPUB_EXTENSION -> EPUB
                extension == DETAILS_EXTENSION || name.equals(COMIC_INFO_NAME, ignoreCase = true) -> DETAILS
                extension in IMAGE_EXTENSIONS && name.substringBeforeLast('.') == COVER_NAME -> COVER
                extension in IMAGE_EXTENSIONS -> IMAGE
                else -> null
            }
        }
    }
}
