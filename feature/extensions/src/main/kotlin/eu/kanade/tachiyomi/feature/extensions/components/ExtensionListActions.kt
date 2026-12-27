package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.runtime.Stable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent

/** What the rows of the Extensions tab lead to. */
@Stable
internal data class ExtensionListActions(
    val onEvent: (ExtensionsEvent) -> Unit,
    /** Opens the details of the extension with this id. */
    val onOpen: (String) -> Unit,
    val onWebsite: (url: String, title: String) -> Unit,
    val onMigrate: (List<WorkKey>) -> Unit,
)
