package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/**
 * The extension list. [steps] holds the install step of each extension being installed or updated, by id, and the
 * error of one that failed until it is tried again. The type chips show only while both kinds are on the device or
 * offered.
 */
@Immutable
data class ExtensionsUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val kind: KindFilter = KindFilter.ALL,
    val sections: List<ExtensionSection> = emptyList(),
    val steps: Map<String, InstallStep> = emptyMap(),
    val isShowingKinds: Boolean = false,
    val isRefreshing: Boolean = false,
    val availableLanguages: List<String> = emptyList(),
    val enabledLanguages: Set<String> = emptySet(),
    val isPickingLanguages: Boolean = false,
    val confirmingUninstall: ExtensionInfo? = null,
    val message: ExtensionsMessage? = null,
) {
    val isEmpty: Boolean get() = !isLoading && sections.isEmpty()
}
