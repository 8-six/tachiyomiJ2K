package eu.kanade.tachiyomi.core.download

import java.io.IOException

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

            validateManga(artifact, pages, expectedPageCount)
        } catch (error: IOException) {
            OfflineRead.Failed(OfflineReadFailure.Incomplete(error.message ?: "Cannot read chapter"))
        }
    }

    fun readNovel(target: DownloadTarget): OfflineRead<NovelOfflineChapter> {
        val artifact =
            layout.findChapterArtifact(target.work, target.chapter, storage)
                ?: return OfflineRead.Failed(OfflineReadFailure.NotFound(target))

        return try {
            if (artifact.isArchive) readNovelArchive(artifact) else readNovelDirectory(artifact)
        } catch (error: IOException) {
            OfflineRead.Failed(OfflineReadFailure.Incomplete(error.message ?: "Cannot read chapter"))
        }
    }

    fun readPageBytes(page: OfflinePage): ByteArray? = readEntry(page.path, page.archiveEntry)

    fun readResourceBytes(resource: OfflineResource): ByteArray? = readEntry(resource.path, resource.archiveEntry)

    private fun validateManga(
        artifact: ChapterArtifact,
        pages: List<OfflinePage>,
        expectedPageCount: Int?,
    ): OfflineRead<MangaOfflineChapter> =
        when {
            pages.isEmpty() -> {
                OfflineRead.Failed(
                    OfflineReadFailure.Incomplete("No pages found in ${artifact.path.value}"),
                )
            }

            expectedPageCount != null && pages.size != expectedPageCount -> {
                OfflineRead.Failed(
                    OfflineReadFailure.Incomplete(
                        "Expected $expectedPageCount pages, found ${pages.size} in ${artifact.path.value}",
                    ),
                )
            }

            else -> {
                OfflineRead.Ready(MangaOfflineChapter(pages = pages))
            }
        }

    private fun readMangaPages(artifact: ChapterArtifact): List<OfflinePage> {
        val names =
            if (artifact.isArchive) {
                readArchive(artifact).keys.filter(::isImageName).sorted()
            } else {
                storage
                    .list(artifact.path)
                    .asSequence()
                    .filter { entry -> !entry.isDirectory && isImageName(entry.name) }
                    .map { entry -> entry.name }
                    .sorted()
                    .toList()
            }

        return names.mapIndexed { index, name ->
            OfflinePage(
                index = index,
                name = name,
                path = if (artifact.isArchive) artifact.path else artifact.path.child(name),
                archiveEntry = if (artifact.isArchive) name else null,
            )
        }
    }

    private fun readNovelArchive(artifact: ChapterArtifact): OfflineRead<NovelOfflineChapter> {
        val entries = readArchive(artifact)
        val documentName =
            DOCUMENT_NAMES.firstOrNull { name -> entries.containsKey(name) }
                ?: return OfflineRead.Failed(
                    OfflineReadFailure.Incomplete("No novel content file found in ${artifact.path.value}"),
                )
        val documentBytes = entries.getValue(documentName)
        val document = documentFrom(documentName, documentBytes)
        val resources =
            entries.keys
                .asSequence()
                .filter { name -> name != documentName }
                .sorted()
                .map { name -> OfflineResource(name = name, path = artifact.path, archiveEntry = name) }
                .toList()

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

    private fun readArchive(artifact: ChapterArtifact): Map<String, ByteArray> {
        val bytes = storage.readBytes(artifact.path) ?: throw IOException("Archive is missing: ${artifact.path.value}")

        return CbzArchive.decode(bytes)
    }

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
            storage.readBytes(path)?.let { bytes -> CbzArchive.decode(bytes)[archiveEntry] }
        } catch (_: IOException) {
            null
        }
    }

    companion object {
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
