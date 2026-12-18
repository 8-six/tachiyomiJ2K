package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry

/** Events that run a failed load again: the Retry button, or coming back from the WebView opened to fix it. */
sealed interface MangaReaderRetryEvent : MangaReaderEvent

internal fun WebViewReturnRetry.handle(
    event: MangaReaderRetryEvent,
    hasError: Boolean,
    reload: () -> Unit,
) {
    when (event) {
        MangaReaderEvent.RetryRequested -> reload()
        MangaReaderEvent.WebViewOpened -> onOpened()
        MangaReaderEvent.Resumed -> if (onReturned() && hasError) reload()
    }
}
