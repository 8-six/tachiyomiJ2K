package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument

/** Where the paragraph spacing goes: the offsets of the newlines that end one paragraph and start the next. */
internal object NovelParagraphBreaks {
    /**
     * A parsed chapter breaks between its blocks, so the newlines inside a table or a poem stay tight. Plain text
     * breaks at a lone newline; a blank line already leaves a gap of its own.
     */
    fun find(
        text: String,
        document: NovelChapterDocument?,
    ): List<Int> {
        val shown = document?.takeIf { parsed -> parsed.text == text }

        return if (shown != null) {
            shown.blocks
                .asSequence()
                .drop(1)
                .map { block -> block.start - 1 }
                .filter { index -> text.getOrNull(index) == '\n' }
                .toList()
        } else {
            text.indices.filter { index -> text.isLoneNewline(index) }
        }
    }

    private fun String.isLoneNewline(index: Int): Boolean =
        this[index] == '\n' && index > 0 && index < lastIndex && this[index - 1] != '\n' && this[index + 1] != '\n'
}
