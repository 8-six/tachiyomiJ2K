package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable

/** The imported fonts the sheet offers, and why the last chosen file was not imported. */
@Immutable
data class NovelFontsState(
    val fonts: List<NovelImportedFont> = emptyList(),
    val problem: NovelFontProblem? = null,
)

/** The imported font the text uses, or null for the bundled [NovelReaderSettings.font], also when its file is gone. */
val NovelReaderUiState.importedFont: NovelImportedFont?
    get() = settings.importedFont?.let { name -> fonts.fonts.firstOrNull { font -> font.name == name } }
