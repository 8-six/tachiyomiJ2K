package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry

/** The error's Open in WebView button and the reader shown again, which retries the failed load once. */
sealed interface NovelReaderWebViewEvent : NovelReaderEvent

internal fun WebViewReturnRetry.handle(
    event: NovelReaderWebViewEvent,
    hasError: Boolean,
    retry: (NovelReaderEvent) -> Unit,
) {
    when (event) {
        NovelReaderEvent.WebViewOpened -> onOpened()
        NovelReaderEvent.Resumed -> if (onReturned() && hasError) retry(NovelReaderEvent.RetryRequested)
    }
}
