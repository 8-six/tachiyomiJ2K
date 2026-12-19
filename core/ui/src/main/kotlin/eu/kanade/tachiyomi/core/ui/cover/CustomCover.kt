package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Image model for a cover the user set on a work. [revision] changes when the cover is replaced, so the
 * memory cache never serves the old picture.
 */
@Immutable
data class CustomCover(
    val key: WorkKey,
    val revision: Long,
)
