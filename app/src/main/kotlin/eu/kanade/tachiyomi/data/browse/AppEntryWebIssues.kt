package eu.kanade.tachiyomi.data.browse

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.manga.state.EntryWebIssues

/** A failed refresh of a work's details reads its Cloudflare check or login as Browse does. */
@Inject
@ContributesBinding(AppScope::class)
class AppEntryWebIssues : EntryWebIssues {
    override fun classify(error: Throwable): CatalogWebIssue? = catalogWebIssue(error)
}
