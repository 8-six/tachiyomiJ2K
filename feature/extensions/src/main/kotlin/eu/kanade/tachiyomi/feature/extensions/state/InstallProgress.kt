package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/**
 * The installs going on: the one at work by its [name], null while only its id is known, and its [position] among
 * the [total] that were asked for together.
 */
@Immutable
data class InstallProgress(
    val name: String?,
    val isUpdate: Boolean,
    val position: Int,
    val total: Int,
)
