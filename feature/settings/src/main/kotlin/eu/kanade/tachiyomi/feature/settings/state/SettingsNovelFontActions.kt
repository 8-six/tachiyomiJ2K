package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/** Runs the font file work a [SettingsEvent.NovelFontFile] asks for and reports each outcome through [onResult]. */
internal class SettingsNovelFontActions(
    private val fonts: SettingsNovelFonts,
    private val scope: CoroutineScope,
    private val onResult: (SettingsEvent) -> Unit,
) {
    private val logger = Logger.getLogger(SettingsNovelFontActions::class.java.name)

    fun run(event: SettingsEvent.NovelFontFile) {
        scope.launch {
            when (event) {
                SettingsEvent.NovelFontsRequested -> onResult(SettingsEvent.NovelFontsLoaded(fonts.fonts()))
                is SettingsEvent.NovelFontFileChosen -> onResult(SettingsEvent.NovelFontImported(import(event.uri)))
                is SettingsEvent.NovelFontDeleteRequested -> delete(event.name)
            }
        }
    }

    @Suppress("TooGenericExceptionCaught") // The picked document's provider throws what it throws.
    private suspend fun import(uri: String): SettingsNovelFontImport =
        try {
            fonts.import(uri)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Cannot import the novel font", error)
            SettingsNovelFontImport(SettingsNovelFontStatus.UNREADABLE)
        }

    private suspend fun delete(name: String) {
        if (fonts.delete(name)) onResult(SettingsEvent.NovelFontDeleted(name))
    }
}
