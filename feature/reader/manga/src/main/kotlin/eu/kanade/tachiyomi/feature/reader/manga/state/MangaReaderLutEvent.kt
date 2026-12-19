package eu.kanade.tachiyomi.feature.reader.manga.state

/** Events of the colour LUT: a file picked to import, the LUT read or imported, or a file that was rejected. */
sealed interface MangaReaderLutEvent : MangaReaderEvent

internal fun MangaReaderUiState.reduceLut(event: MangaReaderLutEvent): MangaReaderUiState =
    when (event) {
        is MangaReaderEvent.LutFileChosen -> copy(lutProblem = null)
        is MangaReaderEvent.LutLoaded -> copy(lut = event.lut, lutProblem = null)
        is MangaReaderEvent.LutImportFailed -> copy(lutProblem = event.problem)
    }
