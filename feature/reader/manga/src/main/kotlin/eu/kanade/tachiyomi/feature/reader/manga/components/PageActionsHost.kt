package eu.kanade.tachiyomi.feature.reader.manga.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.overlays.PageActionsSheet
import eu.kanade.tachiyomi.feature.reader.manga.overlays.PageCoverDialog
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.PageActionMessage
import eu.kanade.tachiyomi.feature.reader.manga.state.PageActionsState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageShare
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The page long-press sheet, the cover question, the result of an action and the share sheet it may open. */
@Composable
internal fun PageActionsHost(
    state: PageActionsState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    seriesMode: ReadingMode? = null,
) {
    val snackbar = remember { SnackbarHostState() }

    SeriesModeEffect(mode = seriesMode, snackbar = snackbar, onEvent = onEvent)

    state.sheet?.let { pages -> PageActionsSheet(pages = pages, onEvent = onEvent) }

    if (state.coverPage != null) PageCoverDialog(onEvent = onEvent)

    PageActionMessageEffect(message = state.message, snackbar = snackbar, onEvent = onEvent)
    PageShareEffect(share = state.share, onEvent = onEvent)
    TachiSnackbarHost(hostState = snackbar, modifier = modifier.navigationBarsPadding())
}

@Composable
private fun PageActionMessageEffect(
    message: PageActionMessage?,
    snackbar: SnackbarHostState,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(message) {
        if (message != null) {
            currentOnEvent(MangaReaderEvent.PageActionMessageShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(resources.getString(message.textRes()))
            }
        }
    }
}

@Composable
private fun PageShareEffect(
    share: PageShare?,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    DisposableEffect(share) {
        if (share != null) {
            val send = share.sendIntent(text = share.text(resources))

            currentOnEvent(MangaReaderEvent.PageShareHandled)

            try {
                context.startActivity(Intent.createChooser(send, resources.getString(UiR.string.ui_share)))
            } catch (_: ActivityNotFoundException) {
                // With no app that takes an image the chooser cannot open; the page stays in the app's cache.
            }
        }

        onDispose {}
    }
}

// J2K's share text: "<series>: Chapter <number>, Page <n>", or the chapter's name when it has no number.
private fun PageShare.text(resources: Resources): String {
    val chapter =
        chapterNumber?.let { number -> resources.getString(R.string.manga_reader_share_chapter, number) }
            ?: chapterTitle
    val pages =
        if (pageNumbers.size > 1) {
            resources.getString(R.string.manga_reader_share_pages, pageNumbers.joinToString("-"))
        } else {
            resources.getString(R.string.manga_reader_share_page, pageNumbers.first())
        }

    return resources.getString(R.string.manga_reader_share_text, workTitle, chapter, pages)
}

private fun PageShare.sendIntent(text: String): Intent {
    val stream = uri.toUri()

    return Intent(Intent.ACTION_SEND)
        .setType("image/*")
        .putExtra(Intent.EXTRA_STREAM, stream)
        .putExtra(Intent.EXTRA_TEXT, text)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .apply {
            // The clip carries the read grant to the app the user picks in the chooser.
            clipData = ClipData.newRawUri(null, stream)
        }
}

@StringRes
private fun PageActionMessage.textRes(): Int =
    when (this) {
        PageActionMessage.SAVED -> R.string.manga_reader_picture_saved
        PageActionMessage.SAVE_FAILED -> R.string.manga_reader_picture_save_failed
        PageActionMessage.SHARE_FAILED -> R.string.manga_reader_share_failed
        PageActionMessage.COVER_UPDATED -> R.string.manga_reader_cover_updated
        PageActionMessage.COVER_NOT_IN_LIBRARY -> R.string.manga_reader_cover_not_in_library
        PageActionMessage.COVER_TOO_LARGE -> R.string.manga_reader_cover_too_large
        PageActionMessage.COVER_FAILED -> R.string.manga_reader_cover_failed
    }

// J2K tells when a work opens in its own reading mode and offers to go back to the default one.
@Composable
private fun SeriesModeEffect(
    mode: ReadingMode?,
    snackbar: SnackbarHostState,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    var shownMode by rememberSaveable { mutableStateOf<ReadingMode?>(null) }
    val currentOnEvent by rememberUpdatedState(onEvent)
    val locale = LocalConfiguration.current.locales[0]
    val label = mode?.let { stringResource(it.labelRes()).lowercase(locale) }
    val text = label?.let { stringResource(R.string.manga_reader_reading_in, it) }
    val action = stringResource(R.string.manga_reader_use_default)

    LaunchedEffect(mode) {
        if (mode != null && text != null && mode != shownMode) {
            shownMode = mode

            val result = snackbar.showSnackbar(message = text, actionLabel = action, duration = SnackbarDuration.Short)

            if (result == SnackbarResult.ActionPerformed) currentOnEvent(MangaReaderEvent.ReadingModeSelected(null))
        }
    }
}
