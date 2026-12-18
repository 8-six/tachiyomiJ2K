package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLut
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutFiles
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutImport
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reads the saved colour LUT once it is turned on and imports picked files, off the main thread, and reports both as
 * reader events. The LUT is read once per session; a newly imported one replaces it.
 */
internal class ReaderLutLoader(
    private val luts: ReaderLutFiles,
    private val ioDispatcher: CoroutineDispatcher,
    private val scope: CoroutineScope,
    private val currentLut: () -> ReaderLut?,
    private val onEvent: (MangaReaderEvent) -> Unit,
) {
    /** Reacts to the events that need the LUT: the settings read at open, the LUT switch and a picked file. */
    fun handle(event: MangaReaderEvent) {
        val isTurnedOn =
            (event as? MangaReaderEvent.SettingsLoaded)?.run { settings.isLutEnabled } == true ||
                (event as? MangaReaderEvent.ColorSettingChanged)?.change == TURNED_ON

        if (isTurnedOn) load()

        (event as? MangaReaderEvent.LutFileChosen)?.let { chosen -> import(chosen.uri) }
    }

    private fun load() {
        if (currentLut() != null) return

        scope.launch {
            val saved = withContext(ioDispatcher) { luts.load() }

            // A file imported meanwhile is newer than the one read here.
            if (saved != null && currentLut() == null) onEvent(MangaReaderEvent.LutLoaded(saved))
        }
    }

    private fun import(uri: String) {
        scope.launch {
            when (val imported = withContext(ioDispatcher) { luts.import(uri) }) {
                is ReaderLutImport.Imported -> {
                    onEvent(MangaReaderEvent.LutLoaded(imported.lut))
                    onEvent(MangaReaderEvent.ColorSettingChanged(ColorSettingChange.LutChosen(imported.name)))
                }

                is ReaderLutImport.Invalid -> {
                    onEvent(MangaReaderEvent.LutImportFailed(imported.problem))
                }
            }
        }
    }

    private companion object {
        val TURNED_ON = ColorSettingChange.LutEnabled(isEnabled = true)
    }
}
