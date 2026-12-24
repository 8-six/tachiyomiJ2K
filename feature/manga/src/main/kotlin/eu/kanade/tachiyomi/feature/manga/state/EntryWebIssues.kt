package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue

/** Names why the site did not answer a refresh, when it can be told; the app reads it from the source's error. */
fun interface EntryWebIssues {
    fun classify(error: Throwable): CatalogWebIssue?
}
