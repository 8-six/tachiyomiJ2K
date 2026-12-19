package eu.kanade.tachiyomi.data.entry

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryLinks
import eu.kanade.tachiyomi.feature.manga.state.EntryLinks

/** The library selection's "Share" asks for the same addresses as the details screen's share. */
@Inject
@ContributesBinding(AppScope::class)
class SourceLibraryLinks(
    private val entryLinks: EntryLinks,
) : LibraryLinks {
    override suspend fun workUrl(key: WorkKey): String? = entryLinks.workUrl(key)
}
