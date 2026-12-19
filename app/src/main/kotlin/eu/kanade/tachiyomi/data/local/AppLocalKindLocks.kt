package eu.kanade.tachiyomi.data.local

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** Reads the locks from the library, where "Read as book" and "Read as comic" store them. */
@Inject
@ContributesBinding(AppScope::class)
class AppLocalKindLocks(
    private val editing: LibraryEditingRepository,
) : LocalKindLocks {
    override fun lockedKind(key: WorkKey): MediaKind? = editing.kinds.lockedKind(key)
}
