package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/**
 * The extension list. [steps] holds the install step of each extension being installed or updated, by id, and the
 * error of one that failed until it is tried again. The type chips show only while both kinds are on the device or
 * offered. [isInstallingPrivately] is the private installer mode, where J2K says "Add" instead of "Install".
 */
@Immutable
data class ExtensionsUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val kind: KindFilter = KindFilter.ALL,
    val sections: List<ExtensionSection> = emptyList(),
    val steps: Map<String, InstallStep> = emptyMap(),
    val isInstallingPrivately: Boolean = false,
    val isShowingKinds: Boolean = false,
    val isRefreshing: Boolean = false,
    val availableLanguages: List<String> = emptyList(),
    val enabledLanguages: Set<String> = emptySet(),
    val isPickingLanguages: Boolean = false,
    val confirmingUninstall: ExtensionInfo? = null,
    val message: ExtensionsMessage? = null,
    /** J2K's one-time notice that some updates may still ask to be installed. */
    val isAskingUpdateAll: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && sections.isEmpty()

    /** True while there is nothing to show yet: an empty list is not an empty one before the repositories answer. */
    val isAwaited: Boolean
        get() {
            val isStillEmpty = isEmpty && isRefreshing

            return isLoading || isStillEmpty
        }

    /** True once the list is shown and the repositories were read, which is when the updates are known. */
    val isRead: Boolean get() = !isLoading && !isRefreshing

    /** True while one of the listed updates runs; the group then offers Cancel in place of Update all. */
    val isUpdating: Boolean
        get() =
            sections.filterIsInstance<ExtensionSection.Updates>().any { section ->
                section.items.any { item -> steps[item.id]?.isWorking == true }
            }
}
