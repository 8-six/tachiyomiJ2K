package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * The extension list. [steps] holds the install step of each extension being installed or updated, by id, and the
 * error of one that failed until it is tried again. [toggledGroups] are the groups that are not as they start.
 * [isInstallingPrivately] is the private installer mode, where J2K says "Add" instead of "Install".
 */
@Immutable
data class ExtensionsUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val kind: KindFilter = KindFilter.ALL,
    val isShowingNsfw: Boolean = true,
    val order: InstalledOrder = InstalledOrder.NAME,
    val groups: ExtensionGroups = ExtensionGroups(),
    val toggledGroups: Set<String> = emptySet(),
    /** The updates share one row until it is opened. */
    val isShowingUpdates: Boolean = false,
    val steps: Map<String, InstallStep> = emptyMap(),
    val isInstallingPrivately: Boolean = false,
    val isRefreshing: Boolean = false,
    val confirmingUninstall: ExtensionInfo? = null,
    val message: ExtensionsMessage? = null,
    /** J2K's one-time notice that some updates may still ask to be installed. */
    val isAskingUpdateAll: Boolean = false,
    val locale: Locale = Locale.getDefault(),
) {
    val isEmpty: Boolean get() = !isLoading && groups.isEmpty

    /** True while there is nothing to show yet: an empty list is not an empty one before the repositories answer. */
    val isAwaited: Boolean
        get() {
            val isStillEmpty = isEmpty && isRefreshing

            return isLoading || isStillEmpty
        }

    /** True once the list is shown and the repositories were read, which is when the updates are known. */
    val isRead: Boolean get() = !isLoading && !isRefreshing

    /** True while one of the listed updates runs; the group then offers Cancel in place of Update. */
    val isUpdating: Boolean get() = groups.updates.any { update -> steps[update.id]?.isWorking == true }

    /** A search shows all it finds, so no group folds while there is one. */
    val isSearching: Boolean get() = query.isNotBlank()

    val isPendingOpen: Boolean
        get() = isOpen(group = ExtensionGroups.PENDING, isOpenAtFirst = true)

    val isInstalledOpen: Boolean
        get() = isOpen(group = ExtensionGroups.INSTALLED, isOpenAtFirst = false)
}

internal fun ExtensionsUiState.isOpen(language: ExtensionLanguage): Boolean =
    isOpen(group = language.group, isOpenAtFirst = isLanguageOf(language.lang, locale))

private fun ExtensionsUiState.isOpen(
    group: String,
    isOpenAtFirst: Boolean,
): Boolean {
    val isToggled = group in toggledGroups

    return isSearching || isToggled != isOpenAtFirst
}
