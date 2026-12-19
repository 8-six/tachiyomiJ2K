package eu.kanade.tachiyomi.core.novel.document

data class ComputedStyle(
    val flow: DocumentFlow = DocumentFlow(),
    val box: BoxStyle = BoxStyle(),
    val text: List<StyleProperty> = emptyList(),
)
