package eu.kanade.tachiyomi.data.entry

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryMetadata

private const val TTL_MILLIS = 30 * 60 * 1000L
private const val MAX_WORKS = 20

/**
 * J2K's `TrackerCoverCache`: what the trackers answered for a work, kept while the app runs so Edit details shows its
 * covers at once. An answer holds for half an hour and for the trackers that gave it.
 */
class CachedEntryMetadata(
    private val delegate: EntryMetadata,
    private val clock: () -> Long,
) : EntryMetadata by delegate {
    private data class Answer(
        val lookup: EntryLookup,
        val services: List<Int>,
        val savedAt: Long,
    )

    // Access-ordered, so the work opened longest ago leaves first.
    private val answers = LinkedHashMap<WorkKey, Answer>(MAX_WORKS, 1f, true)

    override suspend fun lookup(key: WorkKey): EntryLookup {
        val services = delegate.services(key).map { service -> service.id }
        val cached = synchronized(answers) { answers[key] }

        if (cached != null && cached.services == services && clock() - cached.savedAt < TTL_MILLIS) return cached.lookup

        val lookup = delegate.lookup(key)

        if (!lookup.isFailed && lookup.failures.isEmpty()) {
            synchronized(answers) {
                answers[key] = Answer(lookup = lookup, services = services, savedAt = clock())

                if (answers.size > MAX_WORKS) answers.remove(answers.keys.first())
            }
        }

        return lookup
    }
}
