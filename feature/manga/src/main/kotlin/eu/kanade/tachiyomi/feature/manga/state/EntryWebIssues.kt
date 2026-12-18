package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue

/** Names a refresh failure that the work's page in the WebView can fix; the app reads it from the source's error. */
fun interface EntryWebIssues {
    fun classify(error: Throwable): CatalogWebIssue?
}
