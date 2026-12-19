package eu.kanade.tachiyomi.core.novel.document

data class DocumentFlow(
    val language: String? = null,
    val direction: TextDirection = TextDirection.AUTO,
    val writingMode: WritingMode = WritingMode.HORIZONTAL,
    val bidi: BidiMode = BidiMode.NORMAL,
)
