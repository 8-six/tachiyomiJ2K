package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.browse.BrowseSource

/** The source categories of one list: the [active] one ("" for none), all [names] and the dialog on show. */
@Immutable
data class SourceCategoryState(
    val names: List<String> = emptyList(),
    val active: String = "",
    /** What the category on edit can hold: the sources of the enabled languages, by language and name. */
    val sources: List<BrowseSource> = emptyList(),
    val page: SourceCategoryPage? = null,
)
