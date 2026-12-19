package eu.kanade.tachiyomi.feature.reader.novel.state

sealed interface NovelFontImport {
    data class Imported(
        val font: NovelImportedFont,
    ) : NovelFontImport

    data class Failed(
        val problem: NovelFontProblem,
    ) : NovelFontImport
}
