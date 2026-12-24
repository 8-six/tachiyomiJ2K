package eu.kanade.tachiyomi.core.download

import java.io.IOException

@Suppress("TooManyFunctions") // One public function per offline read operation, plus the archive and text helpers.
class OfflineChapterReader(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
) {
    fun readManga(
        target: DownloadTarget,
        expectedPageCount: Int? = null,
    ): OfflineRead<MangaOfflineChapter> {
        val artifact =
            layout.findChapterArtifact(target.work, target.chapter, storage)
                ?: return OfflineRead.Failed(OfflineReadFailure.NotFound(target))

        return try {
            val pages = readMangaPages(artifact)
            val failure = validatePages(artifact = artifact, pages = pages, expectedPageCount = expectedPageCount)

            if (failure == null) {
                OfflineRead.Ready(MangaOfflineChapter(pages = pages))
            } else {
                OfflineRead.Failed(failure)
            }
        } catch (error: IOException) {
            OfflineRead.Failed(OfflineReadFailure.Incomplete(error.message ?: CANNOT_READ_CHAPTER))
        }
    }

    fun readMangaPage(
        target: DownloadTarget,
        name: String,
        expectedPageCount: Int? = null,
    ): OfflineRead<OfflineMangaPage> {
        val artifact =
            layout.findChapterArtifact(target.work, target.chapter, storage)
                ?: return OfflineRead.Failed(OfflineReadFailure.NotFound(target))

        return try {
            if (artifact.isArchive) {
                readArchiveMangaPage(artifact = artifact, name = name, expectedPageCount = expectedPageCount)
            } else {
                readDirectoryMangaPage(artifact = artifact, name = name, expectedPageCount = expectedPageCount)
            }
        } catch (error: IOException) {
            OfflineRead.Failed(OfflineReadFailure.Incomplete(error.message ?: CANNOT_READ_CHAPTER))
        }
    }

    fun readNovel(target: DownloadTarget): OfflineRead<NovelOfflineChapter> {
        val artifact =
            layout.findChapterArtifact(target.work, target.chapter, storage)
                ?: return OfflineRead.Failed(OfflineReadFailure.NotFound(target))

        return try {
            if (artifact.isArchive) readNovelArchive(artifact) else readNovelDirectory(artifact)
        } catch (error: IOException) {
            OfflineRead.Failed(OfflineReadFailure.Incomplete(error.message ?: CANNOT_READ_CHAPTER))
        }
    }

    fun readPageBytes(page: OfflinePage): ByteArray? = readEntry(page.path, page.archiveEntry)

    fun readResourceBytes(resource: OfflineResource): ByteArray? = readEntry(resource.path, resource.archiveEntry)

    fun hasChapter(target: DownloadTarget): Boolean =
        layout.findChapterArtifact(target.work, target.chapter, storage) != null

    private fun readArchiveMangaPage(
        artifact: ChapterArtifact,
        name: String,
        expectedPageCount: Int?,
    ): OfflineRead<OfflineMangaPage> {
        val contents = readArchive(artifact) { entry -> entry == name }
        val pages = pagesFromNames(artifact = artifact, names = contents.names.filter(::isImageName))
        val failure = validatePages(artifact = artifact, pages = pages, expectedPageCount = expectedPageCount)
        val page = pages.firstOrNull { candidate -> candidate.name == name }

        return when {
            failure != null -> OfflineRead.Failed(failure)
            page == null -> OfflineRead.Failed(OfflineReadFailure.PageMissing(name))
            else -> OfflineRead.Ready(OfflineMangaPage(page = page, bytes = contents.entries.getValue(page.name)))
        }
    }

    private fun readDirectoryMangaPage(
        artifact: ChapterArtifact,
        name: String,
        expectedPageCount: Int?,
    ): OfflineRead<OfflineMangaPage> {
        val pages = readMangaPages(artifact)
        val failure = validatePages(artifact = artifact, pages = pages, expectedPageCount = expectedPageCount)
        val page = pages.firstOrNull { candidate -> candidate.name == name }

        return when {
            failure != null -> OfflineRead.Failed(failure)
            page == null -> OfflineRead.Failed(OfflineReadFailure.PageMissing(name))
            else -> readStoredMangaPage(artifact = artifact, page = page)
        }
    }

    private fun readStoredMangaPage(
        artifact: ChapterArtifact,
        page: OfflinePage,
    ): OfflineRead<OfflineMangaPage> {
        val bytes =
            storage.readBytes(page.path)
                ?: return OfflineRead.Failed(
                    OfflineReadFailure.Incomplete("Page is missing in ${artifact.path.value}: ${page.name}"),
                )

        return OfflineRead.Ready(OfflineMangaPage(page = page, bytes = bytes))
    }

    private fun validatePages(
        artifact: ChapterArtifact,
        pages: List<OfflinePage>,
        expectedPageCount: Int?,
    ): OfflineReadFailure? =
        when {
            pages.isEmpty() -> {
                OfflineReadFailure.Incomplete("No pages found in ${artifact.path.value}")
            }

            expectedPageCount != null && pages.size != expectedPageCount -> {
                OfflineReadFailure.Incomplete(
                    "Expected $expectedPageCount pages, found ${pages.size} in ${artifact.path.value}",
                )
            }

            else -> {
                null
            }
        }

    private fun readMangaPages(artifact: ChapterArtifact): List<OfflinePage> {
        val names =
            if (artifact.isArchive) {
                readArchive(artifact) { false }.names.filter(::isImageName)
            } else {
                storage
                    .list(artifact.path)
                    .asSequence()
                    .filter { entry -> !entry.isDirectory && isImageName(entry.name) }
                    .map { entry -> entry.name }
                    .sorted()
                    .toList()
            }

        return pagesFromNames(artifact = artifact, names = names)
    }

    private fun pagesFromNames(
        artifact: ChapterArtifact,
        names: List<String>,
    ): List<OfflinePage> =
        names.mapIndexed { index, name ->
            OfflinePage(
                index = index,
                name = name,
                path = if (artifact.isArchive) artifact.path else artifact.path.child(name),
                archiveEntry = if (artifact.isArchive) name else null,
            )
        }

    private fun readNovelArchive(artifact: ChapterArtifact): OfflineRead<NovelOfflineChapter> {
        val contents = readArchive(artifact) { name -> name in DOCUMENT_NAMES }
        val documentName =
            DOCUMENT_NAMES.firstOrNull { name -> name in contents.names }
                ?: return OfflineRead.Failed(
                    OfflineReadFailure.Incomplete("No novel content file found in ${artifact.path.value}"),
                )
        val documentBytes = contents.entries.getValue(documentName)
        val document = documentFrom(documentName, documentBytes)
        val resources =
            contents.names
                .filter { name -> name != documentName }
                .map { name -> OfflineResource(name = name, path = artifact.path, archiveEntry = name) }

        return OfflineRead.Ready(NovelOfflineChapter(document = document, resources = resources))
    }

    private fun readNovelDirectory(artifact: ChapterArtifact): OfflineRead<NovelOfflineChapter> {
        val files =
            storage
                .list(artifact.path)
                .asSequence()
                .filter { entry -> !entry.isDirectory }
                .map { entry -> entry.name }
                .sorted()
                .toList()
        val documentName =
            DOCUMENT_NAMES.firstOrNull { name -> files.contains(name) }
                ?: return OfflineRead.Failed(
                    OfflineReadFailure.Incomplete("No novel content file found in ${artifact.path.value}"),
                )
        val documentBytes =
            storage.readBytes(artifact.path.child(documentName))
                ?: throw IOException("Novel content file is missing: $documentName")
        val document = documentFrom(documentName, documentBytes)
        val resources =
            files
                .filter { name -> name != documentName }
                .map { name -> OfflineResource(name = name, path = artifact.path.child(name)) }

        return OfflineRead.Ready(NovelOfflineChapter(document = document, resources = resources))
    }

    // Every page asks for the archive again, so only what it needs is kept in memory.
    private fun readArchive(
        artifact: ChapterArtifact,
        isKept: (String) -> Boolean,
    ): CbzArchive.Contents =
        storage.readStream(artifact.path) { input -> CbzArchive.read(input = input, isKept = isKept) }
            ?: throw IOException("Archive is missing: ${artifact.path.value}")

    private fun documentFrom(
        name: String,
        bytes: ByteArray,
    ): NovelDocument =
        when (name) {
            NOVEL_CONTENT_HTML -> {
                NovelDocument.Text(format = NovelTextFormat.HTML, text = String(bytes, Charsets.UTF_8))
            }

            NOVEL_CONTENT_TEXT -> {
                NovelDocument.Text(format = NovelTextFormat.TEXT, text = String(bytes, Charsets.UTF_8))
            }

            else -> {
                NovelDocument.Epub(bytes = bytes)
            }
        }

    private fun readEntry(
        path: DownloadPath,
        archiveEntry: String?,
    ): ByteArray? {
        if (archiveEntry == null) {
            return try {
                storage.readBytes(path)
            } catch (_: IOException) {
                null
            }
        }

        return try {
            storage.readStream(path) { input ->
                CbzArchive.read(input = input) { name -> name == archiveEntry }.entries[archiveEntry]
            }
        } catch (_: IOException) {
            null
        }
    }

    companion object {
        private const val CANNOT_READ_CHAPTER = "Cannot read chapter"

        const val NOVEL_CONTENT_HTML = "content.html"
        const val NOVEL_CONTENT_TEXT = "content.txt"
        const val NOVEL_CONTENT_EPUB = "content.epub"

        private val DOCUMENT_NAMES = listOf(NOVEL_CONTENT_HTML, NOVEL_CONTENT_TEXT, NOVEL_CONTENT_EPUB)
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif")

        private fun isImageName(name: String): Boolean {
            val extension = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()

            return extension in IMAGE_EXTENSIONS
        }
    }
}
