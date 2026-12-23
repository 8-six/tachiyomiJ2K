package eu.kanade.tachiyomi.core.data.recents

import eu.kanade.tachiyomi.domain.release.ReleaseHistory

/** The chapter dates of a library work, for the release calendar. */
data class RecentsReleaseHistory(
    val work: RecentsWork,
    val history: ReleaseHistory,
)
