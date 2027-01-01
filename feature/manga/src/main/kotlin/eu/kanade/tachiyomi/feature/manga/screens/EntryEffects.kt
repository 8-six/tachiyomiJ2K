package eu.kanade.tachiyomi.feature.manga.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubRequest
import eu.kanade.tachiyomi.feature.manga.state.EntryLink
import eu.kanade.tachiyomi.feature.manga.state.EntryMessage
import eu.kanade.tachiyomi.feature.manga.state.EntrySyncResult
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import kotlinx.coroutines.withTimeoutOrNull
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val WEB_VIEW_OFFER_MILLIS = 6_000L

@Composable
internal fun EntryMessageEffect(
    message: EntryMessage?,
    host: SnackbarHostState,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    val text = message?.let { shown -> messageText(shown) }
    val action = message?.let(::actionEvent)
    val actionLabel = action?.let { event -> actionLabel(event) }
    val report by rememberUpdatedState(onWorkEvent)
    val accessibility = LocalAccessibilityManager.current

    LaunchedEffect(message) {
        if (message != null && text != null) {
            val result =
                if (action == EntryWorkEvent.RefreshWebViewOpened) {
                    // It offers the site, but the page under it is in use: a limit of its own, between Material's two,
                    // longer for whoever asked the system for more time.
                    val limit =
                        accessibility?.calculateRecommendedTimeoutMillis(
                            originalTimeoutMillis = WEB_VIEW_OFFER_MILLIS,
                            containsIcons = false,
                            containsText = true,
                            containsControls = true,
                        ) ?: WEB_VIEW_OFFER_MILLIS

                    withTimeoutOrNull(limit) {
                        host.showSnackbar(
                            message = text,
                            actionLabel = actionLabel,
                            duration = SnackbarDuration.Indefinite,
                        )
                    }
                } else {
                    // A read mark to undo shows longer, so there is time to act.
                    host.showSnackbar(
                        message = text,
                        actionLabel = actionLabel,
                        duration =
                            if (action == EntryWorkEvent.ReadUndone) SnackbarDuration.Long else SnackbarDuration.Short,
                    )
                }

            if (result == SnackbarResult.ActionPerformed) action?.let(report)
            report(EntryWorkEvent.MessageShown)
        }
    }
}

// The snackbar's button: undo a removal or a read mark, or open a failed web work's page in the WebView.
private fun actionEvent(message: EntryMessage): EntryWorkEvent? =
    when {
        message == EntryMessage.RemovedFromLibrary -> EntryWorkEvent.RemovalUndone
        message is EntryMessage.ChapterMarked -> EntryWorkEvent.ReadUndone
        (message as? EntryMessage.RefreshFailed)?.hasWebView == true -> EntryWorkEvent.RefreshWebViewOpened
        else -> null
    }

@Composable
@ReadOnlyComposable
private fun actionLabel(event: EntryWorkEvent): String =
    if (event == EntryWorkEvent.RemovalUndone || event == EntryWorkEvent.ReadUndone) {
        stringResource(UiR.string.ui_undo)
    } else {
        stringResource(R.string.entry_browser)
    }

@Composable
@ReadOnlyComposable
private fun messageText(message: EntryMessage): String =
    when (message) {
        is EntryMessage.RefreshFailed -> {
            refreshFailedText(message)
        }

        EntryMessage.TrackingRefreshed -> {
            stringResource(R.string.entry_tracking_refreshed)
        }

        EntryMessage.TrackingRefreshFailed -> {
            stringResource(R.string.entry_tracking_refresh_failed)
        }

        EntryMessage.CoverNotSaved -> {
            stringResource(R.string.entry_cover_not_saved)
        }

        is EntryMessage.DetailsSynced -> {
            syncText(message.result)
        }

        EntryMessage.SourceUnavailable -> {
            stringResource(R.string.entry_source_unavailable)
        }

        EntryMessage.LinkUnavailable -> {
            stringResource(R.string.entry_link_unavailable)
        }

        EntryMessage.RemovedFromLibrary -> {
            stringResource(R.string.entry_removed_from_library)
        }

        is EntryMessage.ChapterMarked -> {
            chapterMarkedText(message)
        }

        is EntryMessage.EpubExported -> {
            epubExportedText(message)
        }

        EntryMessage.EpubNothingToExport -> {
            stringResource(R.string.entry_epub_nothing)
        }

        is EntryMessage.EpubExportFailed -> {
            epubFailedText(message)
        }
    }

@Composable
@ReadOnlyComposable
private fun chapterMarkedText(message: EntryMessage.ChapterMarked): String =
    stringResource(if (message.isRead) R.string.entry_marked_read else R.string.entry_marked_unread)

@Composable
@ReadOnlyComposable
private fun epubFailedText(message: EntryMessage.EpubExportFailed): String =
    message.reason?.let { reason -> stringResource(R.string.entry_epub_failed_reason, reason) }
        ?: stringResource(R.string.entry_epub_failed)

@Composable
@ReadOnlyComposable
private fun syncText(result: EntrySyncResult): String =
    stringResource(
        when (result) {
            EntrySyncResult.SYNCED -> R.string.entry_sync_done
            EntrySyncResult.SYNCED_WITHOUT_COVER -> R.string.entry_sync_without_cover
            EntrySyncResult.UNCHANGED -> R.string.entry_sync_unchanged
            EntrySyncResult.NO_SOURCES -> R.string.entry_sync_no_sources
            EntrySyncResult.FAILED -> R.string.entry_sync_failed
        },
    )

@Composable
@ReadOnlyComposable
private fun refreshFailedText(message: EntryMessage.RefreshFailed): String =
    when (message.webIssue) {
        CatalogWebIssue.CLOUDFLARE -> {
            stringResource(R.string.entry_refresh_failed_cloudflare)
        }

        CatalogWebIssue.LOGIN -> {
            stringResource(R.string.entry_refresh_failed_login)
        }

        CatalogWebIssue.NETWORK -> {
            stringResource(R.string.entry_refresh_failed_network)
        }

        null -> {
            message.reason?.let { reason -> stringResource(R.string.entry_refresh_failed_reason, reason) }
                ?: stringResource(R.string.entry_refresh_failed)
        }
    }

@Composable
@ReadOnlyComposable
private fun epubExportedText(message: EntryMessage.EpubExported): String {
    val exported =
        pluralStringResource(id = R.plurals.entry_epub_exported, count = message.chapters, message.chapters)

    return if (message.skipped > 0) {
        exported + ". " +
            pluralStringResource(id = R.plurals.entry_epub_skipped, count = message.skipped, message.skipped)
    } else {
        exported
    }
}

/**
 * Opens the system's file creator for [request], named "<title>.epub" as J2K names its exports, and reports the picked
 * document, or null when the user backs out or no app can create one.
 */
@Composable
internal fun EntryEpubExportEffect(
    request: EntryEpubRequest?,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    val report by rememberUpdatedState(onWorkEvent)
    val creator =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(EPUB_MIME)) { uri ->
            report(EntryEpubEvent.TargetPicked(uri?.toString()))
        }

    DisposableEffect(request) {
        if (request != null) {
            try {
                creator.launch(request.fileName)
            } catch (_: ActivityNotFoundException) {
                report(EntryEpubEvent.TargetPicked(null))
            }
        }

        onDispose {}
    }
}

private const val EPUB_MIME = "application/epub+zip"

// Share goes through the system sheet; the work's page opens in the app's WebView when the app passes one, other
// links in the browser the user picked as default.
@Composable
internal fun EntryLinkEffect(
    link: EntryLink?,
    onWorkEvent: (EntryWorkEvent) -> Unit,
    onOpenWebView: ((url: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val report by rememberUpdatedState(onWorkEvent)
    val openWebView by rememberUpdatedState(onOpenWebView)

    DisposableEffect(link) {
        val webView = openWebView.takeIf { link?.isWebView == true }

        if (link != null && webView != null) {
            webView(link.url)
            report(EntryWorkEvent.LinkHandled)
        } else if (link != null) {
            val intent =
                if (link.isShare) {
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link.url),
                        null,
                    )
                } else {
                    Intent(Intent.ACTION_VIEW, link.url.toUri())
                }

            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                // No app can take the link; nothing else to offer.
            }

            report(EntryWorkEvent.LinkHandled)
        }

        onDispose {}
    }
}
