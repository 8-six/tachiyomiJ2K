package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The works J2K's selection "Migrate" would move: every picked work still in the library whose source is not the
 * local one, in pick order. J2K shows the action while any picked work is online and skips the local ones.
 */
val LibraryUiState.migrationKeys: List<WorkKey>
    get() {
        val online =
            content
                ?.entries
                .orEmpty()
                .filterNot { entry -> entry.details.source.isLocal }
                .mapTo(HashSet()) { entry -> entry.work.key }

        return selectedKeys.filter { key -> key in online }
    }
