package eu.kanade.tachiyomi.data.local

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.CoroutineDispatcher

/** The kind the user locked a Local work to with "Read as"; blocking, asked from Local's own file thread. */
fun interface LocalKindLocks {
    fun lockedKind(key: WorkKey): MediaKind?
}

/**
 * Local as the catalog and the library update scan it: a work the user locked with "Read as" keeps that kind, so a
 * rescan of its folder neither lists it as the other kind nor reads its EPUB files the other way.
 */
internal fun lockAwareLocalSource(
    roots: LocalRoots,
    ioDispatcher: CoroutineDispatcher,
    locks: LocalKindLocks,
    strings: LocalSourceStrings = LocalSourceStrings(),
): LocalSource =
    LocalSource(
        roots = roots,
        ioDispatcher = ioDispatcher,
        strings = strings,
        novelOverride = { manga ->
            locks.lockedKind(WorkKey(sourceId = LocalSource.ID, path = manga.url))?.let { kind ->
                kind == MediaKind.NOVEL
            }
        },
    )
