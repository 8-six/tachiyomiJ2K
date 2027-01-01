package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * The extension list. [steps] holds the install step of each extension being installed or updated, by id, and the
 * error of one that failed until it is tried again. [toggledGroups] are the languages that are not as they start.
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
    val steps: Map<String, InstallStep> = emptyMap(),
    /** What the drawer's strip says of [steps], null while nothing is being installed. */
    val installing: InstallProgress? = null,
    val isInstallingPrivately: Boolean = false,
    val isRefreshing: Boolean = false,
    val choices: ExtensionChoices = ExtensionChoices(),
    /** How many works of the library come from each source. */
    val works: Map<Long, Int> = emptyMap(),
    /** The extension whose details are open. */
    val openId: String? = null,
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

    /** A search shows all it finds, so no language folds while there is one. */
    val isSearching: Boolean get() = query.isNotBlank()

    /** Null again once it is not on the device any more. */
    val opened: ExtensionInfo? get() = openId?.let(groups::onDevice)

    /** True when there is something to install or to update, which is what the drawer is for. */
    val hasDrawer: Boolean
        get() = installing != null || groups.updates.isNotEmpty() || groups.available.isNotEmpty()
}

/** How many works of the library come from [extension]. */
internal fun ExtensionsUiState.worksFrom(extension: ExtensionInfo): Int =
    extension.sources.sumOf { source -> works[source.id] ?: 0 }

/** The user's own language starts open. */
internal fun ExtensionsUiState.isOpen(language: ExtensionLanguage): Boolean {
    val isToggled = language.group in toggledGroups

    return isSearching || isToggled != isLanguageOf(language.lang, locale)
}
