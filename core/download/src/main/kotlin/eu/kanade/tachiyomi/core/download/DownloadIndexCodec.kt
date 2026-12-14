package eu.kanade.tachiyomi.core.download

import java.util.Base64

object DownloadIndexCodec {
    private const val HEADER = "tachi-download-index 1"
    private const val PART_COUNT = 3

    fun encode(snapshot: Map<DownloadWorkKey, Set<String>>): String {
        val lines = mutableListOf(HEADER)

        snapshot.entries
            .sortedWith(compareBy({ entry -> entry.key.sourceId }, { entry -> entry.key.workPath }))
            .forEach { (work, names) ->
                val encodedPath = encodeField(work.workPath)

                for (name in names.sorted()) {
                    lines.add("${work.sourceId}\t$encodedPath\t${encodeField(name)}")
                }
            }

        return lines.joinToString(separator = "\n", postfix = "\n")
    }

    fun decode(payload: String): Map<DownloadWorkKey, Set<String>> {
        val decoded = mutableMapOf<DownloadWorkKey, MutableSet<String>>()
        val lines = payload.lines()

        if (lines.firstOrNull() != HEADER) return emptyMap()

        for (line in lines.drop(1)) {
            val parts = line.split('\t')
            val parsed = if (parts.size == PART_COUNT) parseLine(parts) else null

            if (parsed != null) {
                decoded.getOrPut(parsed.first) { mutableSetOf() }.add(parsed.second)
            }
        }

        return decoded.mapValues { (_, names) -> names.toSet() }
    }

    private fun parseLine(parts: List<String>): Pair<DownloadWorkKey, String>? {
        val sourceId = parts[0].toLongOrNull()
        val workPath = decodeField(parts[1])
        val name = decodeField(parts[2])

        return if (sourceId != null && workPath != null && name != null) {
            DownloadWorkKey(sourceId = sourceId, workPath = workPath) to name
        } else {
            null
        }
    }

    private fun encodeField(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun decodeField(value: String): String? =
        try {
            String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            null
        }
}
