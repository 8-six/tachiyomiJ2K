package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.data.WorkCoverResult
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Runs J2K's page actions: reads the page bytes, then saves, shares or sets them as the cover, and reports back. */
internal class PageActionRunner(
    private val key: WorkKey,
    private val services: MangaReaderServices,
    private val scope: CoroutineScope,
    private val onEvent: (MangaReaderEvent) -> Unit,
) {
    /** Runs what a page event asks for once the state has taken it: an export, or the confirmed cover. */
    fun handle(
        before: MangaReaderUiState,
        event: MangaReaderPageEvent,
        chapter: Chapter?,
    ) {
        val current = chapter ?: return
        val sheet = before.pageActions.sheet
        val coverPage = before.pageActions.coverPage

        if (event is MangaReaderEvent.PageActionChosen && sheet != null) {
            run(action = event.action, pages = sheet, chapter = current, state = before)
        } else if (event == MangaReaderEvent.CoverConfirmed && coverPage != null) {
            setCover(page = coverPage, chapter = current, names = before.pages)
        }
    }

    private fun run(
        action: PageAction,
        pages: LongPressedPages,
        chapter: Chapter,
        state: MangaReaderUiState,
    ) {
        // Set as cover waits for the confirmation, which comes back as CoverConfirmed.
        if (action.kind != PageActionKind.SET_COVER) {
            export(
                indices = pages.pagesOf(action.target),
                isFirstOnLeft = pages.isPageOnLeft,
                chapter = chapter,
                state = state,
                isShare = action.kind == PageActionKind.SHARE,
            )
        }
    }

    private fun setCover(
        page: Int,
        chapter: Chapter,
        names: List<String>,
    ) {
        scope.launch {
            val image = read(page = page, chapter = chapter, names = names)
            val message =
                if (image == null) {
                    PageActionMessage.COVER_FAILED
                } else {
                    when (services.editing.custom.setCover(key = key, bytes = image.bytes)) {
                        WorkCoverResult.SAVED -> PageActionMessage.COVER_UPDATED
                        WorkCoverResult.NOT_IN_LIBRARY -> PageActionMessage.COVER_NOT_IN_LIBRARY
                        WorkCoverResult.TOO_LARGE -> PageActionMessage.COVER_TOO_LARGE
                        WorkCoverResult.MISSING -> PageActionMessage.COVER_FAILED
                    }
                }

            onEvent(MangaReaderEvent.PageActionFinished(message))
        }
    }

    @Suppress("LongParameterList") // The pages, their layout and the chapter they come from describe one export.
    private fun export(
        indices: List<Int>,
        isFirstOnLeft: Boolean,
        chapter: Chapter,
        state: MangaReaderUiState,
        isShare: Boolean,
    ) {
        scope.launch {
            val images = indices.map { page -> read(page = page, chapter = chapter, names = state.pages) }
            val first = images.firstOrNull()
            val exported =
                first?.takeIf { images.all { image -> image != null } }?.let { image ->
                    ExportedPage(
                        workTitle = state.title,
                        chapterTitle = chapter.title,
                        first = image,
                        second = images.getOrNull(1),
                        isFirstOnLeft = isFirstOnLeft,
                        background = state.settings.background.joinColor,
                    )
                }

            if (isShare) share(exported = exported, chapter = chapter) else save(exported)
        }
    }

    private suspend fun save(exported: ExportedPage?) {
        val isSaved = exported != null && services.pageExport.save(exported)

        onEvent(
            MangaReaderEvent.PageActionFinished(
                if (isSaved) PageActionMessage.SAVED else PageActionMessage.SAVE_FAILED,
            ),
        )
    }

    private suspend fun share(
        exported: ExportedPage?,
        chapter: Chapter,
    ) {
        val uri = exported?.let { page -> services.pageExport.share(page) }

        if (exported == null || uri == null) {
            onEvent(MangaReaderEvent.PageActionFinished(PageActionMessage.SHARE_FAILED))
        } else {
            onEvent(
                MangaReaderEvent.PageShareReady(
                    PageShare(
                        uri = uri,
                        workTitle = exported.workTitle,
                        chapterTitle = chapter.title,
                        chapterNumber = chapter.chapterNumber?.takeIf { number -> number >= 0 }?.let(::formatNumber),
                        pageNumbers = listOfNotNull(exported.first.number, exported.second?.number),
                    ),
                ),
            )
        }
    }

    private suspend fun read(
        page: Int,
        chapter: Chapter,
        names: List<String>,
    ): PageImage? {
        val name = names.getOrNull(page)
        val result =
            name?.let { content ->
                services.content.mangaPageBytes(key = key, chapterPath = chapter.path, name = content)
            }

        return (result as? ChapterContentResult.Ready)?.let { ready ->
            PageImage(number = page + 1, bytes = ready.content)
        }
    }

    private fun formatNumber(number: Double): String =
        DecimalFormat("#.###", DecimalFormatSymbols(Locale.ROOT)).format(number)
}
