package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** The add or edit dialog. [original] is the URL being edited, null for a new repository. */
@Immutable
data class RepoEditor(
    val kind: RepoKind,
    val original: String? = null,
    val text: String = "",
    val error: RepoError? = null,
    val isSaving: Boolean = false,
)
