package eu.kanade.tachiyomi.core.download

@Suppress("ReturnCount", "TooManyFunctions") // Field parsers reject malformed wire rows with guards.
object DownloadQueueCodec {
    private const val HEADER = "tachi-download-queue 2"
    private const val LEGACY_HEADER = "tachi-download-queue 1"
    private const val PAUSED_FIELD = "paused"
    private const val FIELD_COUNT = 14
    private const val LEGACY_FIELD_COUNT = 12
    private const val NULL_FIELD = "!"

    fun encode(
        tasks: List<DownloadTask>,
        isPaused: Boolean,
    ): String {
        val lines = mutableListOf(HEADER, "$PAUSED_FIELD\t${if (isPaused) "1" else "0"}")

        for (task in tasks) {
            val target = task.target
            val fields =
                listOf(
                    task.status.name,
                    task.progress.downloadedFiles.toString(),
                    task.progress.totalFiles.toString(),
                    target.work.source.id
                        .toString(),
                    encodeField(target.work.source.name),
                    encodeField(target.work.path),
                    encodeField(target.work.title),
                    encodeField(target.chapter.path),
                    encodeField(target.chapter.title),
                    encodeNullable(target.chapter.scanlator),
                    target.chapter.sourceOrder.toString(),
                    encodeNullable(task.error),
                    target.chapter.dateUpload.toString(),
                    encodeNullableNumber(target.chapter.chapterNumber),
                )

            lines.add(fields.joinToString("\t"))
        }

        return lines.joinToString(separator = "\n", postfix = "\n")
    }

    fun decode(payload: String): DownloadQueueDecodeResult {
        if (payload.isEmpty()) return DownloadQueueDecodeResult.Corrupt("empty payload")

        val rawLines = payload.split('\n')
        val lines = if (rawLines.lastOrNull() == "") rawLines.dropLast(1) else rawLines
        val header = lines.firstOrNull()

        if (header != HEADER && header != LEGACY_HEADER) {
            return DownloadQueueDecodeResult.Corrupt("missing queue header")
        }

        if (lines.size < 2) {
            return DownloadQueueDecodeResult.Corrupt("missing pause flag")
        }

        val isPaused = parsePauseFlag(lines[1]) ?: return DownloadQueueDecodeResult.Corrupt("invalid pause flag")
        val fieldCount = if (header == LEGACY_HEADER) LEGACY_FIELD_COUNT else FIELD_COUNT
        val tasks =
            parseTasks(lines = lines.drop(2), fieldCount = fieldCount)
                ?: return DownloadQueueDecodeResult.Corrupt("invalid task line")

        return DownloadQueueDecodeResult.Decoded(tasks = tasks, isPaused = isPaused)
    }

    private fun parsePauseFlag(line: String): Boolean? {
        val parts = line.split('\t')

        if (parts.size != 2 || parts[0] != PAUSED_FIELD) return null

        return when (parts[1]) {
            "0" -> false
            "1" -> true
            else -> null
        }
    }

    private fun parseTasks(
        lines: List<String>,
        fieldCount: Int,
    ): List<DownloadTask>? {
        val tasks = mutableListOf<DownloadTask>()
        val keys = mutableSetOf<DownloadKey>()
        val isValid =
            lines.all { line ->
                val task = parseTask(line = line, fieldCount = fieldCount)

                task != null && keys.add(task.key) && tasks.add(task)
            }

        return if (isValid) tasks else null
    }

    private fun parseTask(
        line: String,
        fieldCount: Int,
    ): DownloadTask? {
        val parts = line.split('\t')
        val status = if (parts.size == fieldCount) parseStatus(parts[0]) else null

        if (status == null) return null

        val progress = parseProgress(downloadedFiles = parts[1], totalFiles = parts[2])
        val sortFields = parseSortFields(parts = parts, fieldCount = fieldCount)
        val target = sortFields?.let { fields -> parseTarget(parts = parts, fields = fields) }
        val error = decodeOptional(parts[11])

        return if (progress == null || target == null || error == null) {
            null
        } else {
            DownloadTask(target = target, status = status, error = error.value, progress = progress)
        }
    }

    private fun parseStatus(value: String): DownloadStatus? =
        DownloadStatus.entries.firstOrNull { entry -> entry.name == value }

    private fun parseProgress(
        downloadedFiles: String,
        totalFiles: String,
    ): DownloadProgress? {
        val downloaded = downloadedFiles.toIntOrNull()
        val total = totalFiles.toIntOrNull()

        return if (downloaded == null || total == null) {
            null
        } else {
            try {
                DownloadProgress(downloadedFiles = downloaded, totalFiles = total)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }

    private fun parseSortFields(
        parts: List<String>,
        fieldCount: Int,
    ): SortFields? {
        if (fieldCount == LEGACY_FIELD_COUNT) return SortFields(dateUpload = 0L, chapterNumber = null)

        val dateUpload = parts[12].toLongOrNull() ?: return null
        val chapterNumber = decodeOptionalNumber(parts[13]) ?: return null

        return SortFields(dateUpload = dateUpload, chapterNumber = chapterNumber.value)
    }

    private fun parseTarget(
        parts: List<String>,
        fields: SortFields,
    ): DownloadTarget? {
        val sourceId = parts[3].toLongOrNull() ?: return null
        val sourceName = decodeField(parts[4]) ?: return null
        val workPath = decodeField(parts[5]) ?: return null
        val workTitle = decodeField(parts[6]) ?: return null
        val chapterPath = decodeField(parts[7]) ?: return null
        val chapterTitle = decodeField(parts[8]) ?: return null
        val scanlator = decodeOptional(parts[9]) ?: return null
        val sourceOrder = parts[10].toLongOrNull() ?: return null

        return DownloadTarget(
            work =
                DownloadWork(
                    source = DownloadSource(id = sourceId, name = sourceName),
                    path = workPath,
                    title = workTitle,
                ),
            chapter =
                DownloadChapter(
                    path = chapterPath,
                    title = chapterTitle,
                    scanlator = scanlator.value,
                    sourceOrder = sourceOrder,
                    dateUpload = fields.dateUpload,
                    chapterNumber = fields.chapterNumber,
                ),
        )
    }

    private fun encodeField(value: String): String = Base64FieldCodec.encode(value)

    private fun encodeNullable(value: String?): String = if (value == null) NULL_FIELD else encodeField(value)

    private fun encodeNullableNumber(value: Double?): String = value?.toString() ?: NULL_FIELD

    private fun decodeField(value: String): String? = Base64FieldCodec.decode(value)

    private fun decodeOptional(value: String): DecodedField? =
        if (value == NULL_FIELD) {
            DecodedField(null)
        } else {
            decodeField(value)?.let { decoded -> DecodedField(decoded) }
        }

    private fun decodeOptionalNumber(value: String): DecodedNumber? =
        if (value == NULL_FIELD) {
            DecodedNumber(null)
        } else {
            value.toDoubleOrNull()?.let { decoded -> DecodedNumber(decoded) }
        }

    private data class DecodedField(
        val value: String?,
    )

    private data class DecodedNumber(
        val value: Double?,
    )

    private data class SortFields(
        val dateUpload: Long,
        val chapterNumber: Double?,
    )
}
