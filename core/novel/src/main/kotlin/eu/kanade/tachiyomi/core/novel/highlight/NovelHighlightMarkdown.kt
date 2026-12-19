package eu.kanade.tachiyomi.core.novel.highlight

/** Exports highlights as Markdown, grouped by chapter, for reading outside the app. */
object NovelHighlightMarkdown {
    /** A highlight with the name of its chapter. */
    data class Entry(
        val highlight: NovelHighlight,
        val chapterName: String,
    )

    /**
     * The highlights as one document: `# <title>`, then per chapter `## <chapter name>` and each highlight quoted
     * line by line, with its trimmed note after a blank line when it has one. [entries] are in reading order; a blank
     * line separates items; the document ends with a single newline.
     */
    fun export(
        title: String,
        entries: List<Entry>,
    ): String {
        val out = StringBuilder()
        // Consecutive entries of one chapter share its heading; two chapters with the same name stay apart.
        var chapterPath: String? = null

        out.append("# ").append(title).append('\n')

        entries.forEach { entry ->
            if (entry.highlight.chapterPath != chapterPath) {
                chapterPath = entry.highlight.chapterPath
                out.append("\n## ").append(entry.chapterName).append('\n')
            }

            out.append('\n')

            entry.highlight.text.lines().forEach { line ->
                if (line.isBlank()) out.append(">\n") else out.append("> ").append(line).append('\n')
            }

            val note =
                entry.highlight.note
                    ?.trim()
                    .orEmpty()

            if (note.isNotEmpty()) out.append('\n').append(note).append('\n')
        }

        return out.toString().trimEnd('\n', '\r') + "\n"
    }
}
