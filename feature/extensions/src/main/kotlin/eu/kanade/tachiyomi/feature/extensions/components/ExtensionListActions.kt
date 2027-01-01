package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.runtime.Stable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSourceInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent

/** What the rows of the Extensions tab lead to. */
@Stable
internal data class ExtensionListActions(
    val onEvent: (ExtensionsEvent) -> Unit,
    /** Opens the page of a source. */
    val onSource: (ExtensionSourceInfo) -> Unit,
    val onSourceSettings: (ExtensionSourceInfo) -> Unit,
    val onWebsite: (url: String, title: String, sourceId: Long?) -> Unit,
    val onMigrate: (List<WorkKey>) -> Unit,
)
