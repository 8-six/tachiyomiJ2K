package eu.kanade.tachiyomi.core.download

class DownloadLayout(
    val root: DownloadPath = DownloadPath.ROOT,
) {
    fun sourceDir(source: DownloadSource): DownloadPath = root.child(validFilename(source.name))

    fun workDir(work: DownloadWork): DownloadPath = sourceDir(work.source).child(validFilename(work.title))

    fun chapterDirName(
        chapter: DownloadChapter,
        includeBlank: Boolean = false,
    ): String {
        val combined =
            when {
                !chapter.scanlator.isNullOrBlank() -> "${chapter.scanlator}_${chapter.title}"
                includeBlank -> "_${chapter.title}"
                else -> chapter.title
            }

        return validFilename(combined)
    }

    fun chapterDir(
        work: DownloadWork,
        chapter: DownloadChapter,
    ): DownloadPath = workDir(work).child(chapterDirName(chapter))

    fun chapterArchive(
        work: DownloadWork,
        chapter: DownloadChapter,
    ): DownloadPath = workDir(work).child("${chapterDirName(chapter)}$CBZ_SUFFIX")

    fun tempDir(
        work: DownloadWork,
        chapter: DownloadChapter,
    ): DownloadPath = workDir(work).child("${chapterDirName(chapter)}$TMP_SUFFIX")

    fun tempArchive(
        work: DownloadWork,
        chapter: DownloadChapter,
    ): DownloadPath = workDir(work).child("${chapterDirName(chapter)}$CBZ_SUFFIX$TMP_SUFFIX")

    /** The folder names only [chapter] uses. The bare title may be the same chapter of another group. */
    internal fun ownChapterDirNames(chapter: DownloadChapter): List<String> =
        listOf(chapterDirName(chapter), chapterDirName(chapter, includeBlank = true)).distinct()

    /** Every folder name that counts as [chapter], the best match first, as J2K looks for them. */
    fun validChapterDirNames(chapter: DownloadChapter): List<String> =
        listOf(
            chapterDirName(chapter),
            chapterDirName(chapter, includeBlank = true),
            validFilename(chapter.title),
        ).distinct()

    fun findChapterArtifact(
        work: DownloadWork,
        chapter: DownloadChapter,
        storage: DownloadStorage,
    ): ChapterArtifact? {
        val directory = workDir(work)
        val candidates =
            validChapterDirNames(chapter).flatMap { name ->
                listOf(
                    ChapterArtifact(path = directory.child(name), isArchive = false),
                    ChapterArtifact(path = directory.child("$name$CBZ_SUFFIX"), isArchive = true),
                )
            }

        return candidates.firstOrNull { artifact -> storage.exists(artifact.path) }
    }

    companion object {
        const val TMP_SUFFIX = "_tmp"
        const val CBZ_SUFFIX = ".cbz"
    }
}
