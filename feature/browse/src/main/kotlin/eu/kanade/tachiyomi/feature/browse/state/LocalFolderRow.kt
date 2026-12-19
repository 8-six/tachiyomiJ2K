package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.local.LocalFolderStatus
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel

/** [label] is null when the URI has no document id to show; the row then shows the URI. */
data class LocalFolderRow(
    val uri: String,
    val label: SafTreeLabel?,
    val status: LocalFolderStatus,
)
