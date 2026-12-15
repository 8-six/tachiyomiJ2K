package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot

fun interface ReaderExitProgress {
    fun save(
        key: WorkKey,
        progress: ProgressSnapshot,
        previous: ProgressSnapshot?,
    )
}
