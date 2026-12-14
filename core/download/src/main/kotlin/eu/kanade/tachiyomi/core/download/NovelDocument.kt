package eu.kanade.tachiyomi.core.download

sealed interface NovelDocument {
    data class Text(
        val format: NovelTextFormat,
        val text: String,
    ) : NovelDocument

    data class Epub(
        val bytes: ByteArray,
    ) : NovelDocument
}
