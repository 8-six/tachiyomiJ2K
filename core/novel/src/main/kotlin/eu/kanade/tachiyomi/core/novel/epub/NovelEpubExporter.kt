package eu.kanade.tachiyomi.core.novel.epub

import eu.kanade.tachiyomi.core.novel.NovelChapterFiles
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Exports downloaded novel chapters as one EPUB 3 book, with the entry's cover and details. */
object NovelEpubExporter {
    private val MODIFIED_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC)

    // A media type matches when any of its signatures does; a signature is byte runs at offsets that must all match.
    private val IMAGE_SIGNATURES: Map<String, List<Map<Int, ByteArray>>> =
        mapOf(
            "image/jpeg" to listOf(mapOf(0 to bytesOf(0xFF, 0xD8, 0xFF))),
            "image/png" to listOf(mapOf(0 to bytesOf(0x89, 0x50, 0x4E, 0x47))),
            "image/gif" to listOf(mapOf(0 to ascii("GIF8"))),
            "image/webp" to listOf(mapOf(0 to ascii("RIFF"), 8 to ascii("WEBP"))),
            "image/avif" to listOf("ftypavif", "ftypavis").map { mapOf(4 to ascii(it)) },
            "image/heif" to listOf("ftypheic", "ftypheix", "ftypmif1").map { mapOf(4 to ascii(it)) },
            "image/svg+xml" to listOf("<svg", "<?xml").map { mapOf(0 to ascii(it)) },
        )

    data class Entry(
        val title: String,
        val authors: List<String>,
        val description: String?,
        val language: String,
        val sourceId: Long,
        val url: String,
        val cover: ByteArray?,
    )

    /** A downloaded chapter: its name and every file of its download, by file name. */
    data class DownloadedChapter(
        val name: String,
        val files: Map<String, ByteArray>,
    )

    /**
     * Writes [chapters] (in that order) to [output] and returns how many were exported. Chapters without
     * [NovelChapterFiles.CONTENT] are skipped; nothing is written when none is left.
     */

    fun export(
        entry: Entry,
        chapters: List<DownloadedChapter>,
        output: OutputStream,
        now: Instant = Instant.now(),
    ): Int {
        val bookChapters =
            chapters.mapNotNull { chapter ->
                chapter.files[NovelChapterFiles.CONTENT]?.let { content ->
                    bookChapter(chapter, content.toString(Charsets.UTF_8))
                }
            }

        if (bookChapters.isEmpty()) return 0

        val book =
            NovelEpubWriter.Book(
                title = entry.title,
                authors =
                    entry.authors
                        .asSequence()
                        .flatMap { it.split(",") }
                        .map(String::trim)
                        .filter(String::isNotEmpty)
                        .distinct()
                        .toList(),
                description = entry.description,
                language = entry.language.takeIf { it.isNotBlank() && it != "all" && it != "other" } ?: "und",
                identifier = "urn:tachiyomi:${entry.sourceId}:${entry.url.hashCode().toUInt()}",
                cover = entry.cover?.let(::imageResource),
                chapters = bookChapters,
                modified = MODIFIED_FORMAT.format(now.truncatedTo(ChronoUnit.SECONDS)),
            )

        NovelEpubWriter.write(book, output)

        return bookChapters.size
    }

    /** The image media type from the file signature, or null for a file that is not a supported image. */
    fun imageMime(bytes: ByteArray): String? =
        IMAGE_SIGNATURES.entries
            .firstOrNull { (_, signatures) -> bytes.matchesAny(signatures) }
            ?.key

    private fun bookChapter(
        chapter: DownloadedChapter,
        html: String,
    ): NovelEpubWriter.Chapter {
        val images =
            chapter.files
                .filterKeys { it != NovelChapterFiles.CONTENT }
                .mapNotNull { (name, bytes) -> imageResource(bytes)?.let { name to it } }
                .toMap()

        return NovelEpubWriter.Chapter(chapter.name, html, images)
    }

    private fun imageResource(bytes: ByteArray): NovelEpubWriter.Resource? =
        imageMime(bytes)?.let { NovelEpubWriter.Resource(bytes, it) }

    private fun bytesOf(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    private fun ascii(text: String): ByteArray = text.toByteArray(Charsets.US_ASCII)

    private fun ByteArray.matchesAny(signatures: List<Map<Int, ByteArray>>): Boolean =
        signatures.any { runs -> runs.all { (offset, run) -> matchesAt(offset, run) } }

    private fun ByteArray.matchesAt(
        offset: Int,
        run: ByteArray,
    ): Boolean = size >= offset + run.size && run.indices.all { this[offset + it] == run[it] }
}
