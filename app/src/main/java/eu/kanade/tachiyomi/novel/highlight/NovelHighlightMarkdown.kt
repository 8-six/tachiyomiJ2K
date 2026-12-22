package eu.kanade.tachiyomi.novel.highlight

// 8SIX -->

/** Exports highlights as Markdown, grouped by chapter, for reading outside the app. */
object NovelHighlightMarkdown {
    /**
     * The highlights as one document: `# <title>`, then per chapter `## <chapter name>` and each highlight
     * quoted line by line, with its trimmed note after a blank line when it has one. Entries are expected in
     * reading order (as NovelHighlightRepository.forManga returns them); a blank line separates items; the document ends with a single newline.
     */
    fun export(
        title: String,
        entries: List<NovelHighlightRepository.Entry>,
    ): String {
        val out = StringBuilder()
        out.append("# ").append(title).append('\n')
        // Consecutive entries of one chapter share its heading; two chapters with the same name stay apart
        var chapterId: Long? = null
        entries.forEach { entry ->
            if (entry.highlight.chapterId != chapterId) {
                chapterId = entry.highlight.chapterId
                out.append("\n## ").append(entry.chapterName).append('\n')
            }
            run {
                out.append('\n')
                entry.highlight.text.lines().ifEmpty { listOf("") }.forEach { line ->
                    if (line.isBlank()) {
                        out.append(">\n")
                    } else {
                        out.append("> ").append(line).append('\n')
                    }
                }
                val note =
                    entry.highlight.note
                        ?.trim()
                        .orEmpty()
                if (note.isNotEmpty()) {
                    out.append('\n').append(note).append('\n')
                }
            }
        }
        return out.toString().trimEnd('\n', '\r') + "\n"
    }
}
// 8SIX <--
