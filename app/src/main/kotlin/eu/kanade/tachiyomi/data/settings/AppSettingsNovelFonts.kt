package eu.kanade.tachiyomi.data.settings

import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontFiles
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontImport
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontProblem
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImportedFont
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFont
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFontImport
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFontStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFonts
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** The settings page's view of the novel reader's font folder. */
class AppSettingsNovelFonts(
    private val files: NovelFontFiles,
    private val ioDispatcher: CoroutineDispatcher,
) : SettingsNovelFonts {
    override suspend fun fonts(): List<SettingsNovelFont> =
        withContext(ioDispatcher) { files.fonts().map { font -> font.toSettings() } }

    override suspend fun import(uri: String): SettingsNovelFontImport =
        withContext(ioDispatcher) {
            when (val result = files.import(uri)) {
                is NovelFontImport.Imported -> {
                    SettingsNovelFontImport(SettingsNovelFontStatus.IMPORTED, result.font.toSettings())
                }

                is NovelFontImport.Failed -> {
                    SettingsNovelFontImport(result.problem.toStatus())
                }
            }
        }

    override suspend fun delete(name: String): Boolean = withContext(ioDispatcher) { files.delete(name) }

    private fun NovelImportedFont.toSettings() = SettingsNovelFont(name = name, label = displayName)

    private fun NovelFontProblem.toStatus(): SettingsNovelFontStatus =
        when (this) {
            NovelFontProblem.UNSUPPORTED_TYPE -> SettingsNovelFontStatus.UNSUPPORTED_TYPE
            NovelFontProblem.NOT_A_FONT -> SettingsNovelFontStatus.NOT_A_FONT
            NovelFontProblem.TOO_LARGE -> SettingsNovelFontStatus.TOO_LARGE
            NovelFontProblem.UNREADABLE -> SettingsNovelFontStatus.UNREADABLE
        }
}
