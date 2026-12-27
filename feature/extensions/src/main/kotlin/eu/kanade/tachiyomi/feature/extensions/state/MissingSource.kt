package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** A source that nothing on the device provides, although [works] of the library come from it. */
@Immutable
data class MissingSource(
    val id: Long,
    val name: String,
    val works: List<WorkKey>,
    val kind: ExtensionKind = ExtensionKind.MANGA,
    /** Known while a repository offers the source. */
    val iconUrl: String? = null,
    val isNsfw: Boolean = false,
)
