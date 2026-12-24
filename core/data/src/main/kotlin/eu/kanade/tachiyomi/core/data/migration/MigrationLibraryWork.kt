package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * One library work as J2K's migration source list counts it. [sourceName] is null when no installed source has
 * the id, which J2K shows as "not installed". [isSourceObsolete] marks an installed source whose extension no
 * repository offers any more, which J2K shows as orphaned. [coverUrl] is the work's cover, shown in the work list.
 */
data class MigrationLibraryWork(
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val sourceName: String?,
    val sourceLanguage: String = "",
    val coverUrl: String? = null,
    val isSourceObsolete: Boolean = false,
    /** The name of a source that is not installed, when one is known. */
    val savedSourceName: String? = null,
)
