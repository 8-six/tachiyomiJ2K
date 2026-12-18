package eu.kanade.tachiyomi.feature.reader.novel.state

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Runs the sheet's font imports and removals on the IO dispatcher and reports each outcome as an event. */
internal class NovelFontActions(
    private val files: NovelFontFiles,
    private val ioDispatcher: CoroutineDispatcher,
    private val scope: CoroutineScope,
    private val onEvent: (NovelReaderEvent) -> Unit,
) {
    /** Starts the file work [event] asks for; true when the event changed the settings, which then need saving. */
    fun handle(event: NovelFontEvent): Boolean =
        when (event) {
            is NovelFontEvent.FontImportRequested -> {
                scope.launch { onEvent(import(event.uri)) }
                false
            }

            is NovelFontEvent.FontDeleteRequested -> {
                scope.launch {
                    val isDeleted = withContext(ioDispatcher) { files.delete(event.name) }

                    if (isDeleted) onEvent(NovelFontEvent.FontDeleted(event.name))
                }

                false
            }

            is NovelFontEvent.FontImported,
            is NovelFontEvent.FontDeleted,
            -> {
                true
            }

            is NovelFontEvent.FontsLoaded,
            is NovelFontEvent.FontImportFailed,
            -> {
                false
            }
        }

    private suspend fun import(uri: String): NovelFontEvent =
        when (val result = withContext(ioDispatcher) { files.import(uri) }) {
            is NovelFontImport.Imported -> NovelFontEvent.FontImported(result.font)
            is NovelFontImport.Failed -> NovelFontEvent.FontImportFailed(result.problem)
        }
}
