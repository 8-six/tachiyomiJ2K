package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The work J2K's selection "Migrate" would move: the one picked work, while its source is not the
 * local one. Several works wait for the batch migration screen.
 */
val LibraryUiState.migrationKey: WorkKey?
    get() {
        val key = selectedKeys.singleOrNull() ?: return null
        val entry = content?.run { entries.firstOrNull { candidate -> candidate.work.key == key } }

        return key.takeIf { entry != null && !entry.details.source.isLocal }
    }
