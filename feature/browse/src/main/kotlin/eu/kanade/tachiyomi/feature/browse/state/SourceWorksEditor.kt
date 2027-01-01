package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.ui.components.CategoryChange
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Opens the results of a source, and moves the picked ones in and out of the library. */
internal class SourceWorksEditor(
    private val library: SourceLibrary,
    private val catalog: SourceCatalog?,
    private val state: MutableStateFlow<SourceUiState>,
    /** Runs a change of the library that may fail; the screen stays usable, with its picks. */
    private val launchSafely: (suspend () -> Unit) -> Unit,
) {
    private val removal = LibraryRemoval(library)

    /** The screen is gone, and with it the offer to undo. */
    fun settle() {
        removal.settle()
    }

    fun onEvent(event: SourceEvent.Entries) {
        when (event) {
            is SourceEvent.EntryClicked -> click(event.item)
            SourceEvent.EntryOpened -> state.update { it.copy(openedEntry = null) }
            is SourceEvent.EntryLongClicked -> state.update { it.pickedUpTo(event.item.key) }
            SourceEvent.RemovalConfirmed -> confirmRemoval()
            SourceEvent.RemovalDismissed -> state.update { it.copy(removal = emptyList()) }
            SourceEvent.RemovalUndone -> removal.taken()?.let { taken -> launchSafely { library.restore(taken) } }
            is SourceEvent.CategoriesPicked -> pickCategories(event.change)
            SourceEvent.CategoryPickDismissed -> state.update { it.copy(categoryPick = null) }
            SourceEvent.NoticeShown -> hideNotice()
        }
    }

    fun onEvent(event: SourceEvent.Selection) {
        val picks = state.value.picks

        if (picks.isEmpty()) return

        when (event) {
            SourceEvent.SelectionAdded -> add(picks.filterNot { pick -> pick.isInLibrary }.items())
            SourceEvent.SelectionRemovalAsked -> state.update { it.askedToRemove(picks) }
            SourceEvent.SelectionCategoriesOpened -> openCategories(picks.items())
            SourceEvent.SelectionShared -> share(picks.items())
        }
    }

    private fun click(item: CatalogItem) {
        if (state.value.isSelecting) {
            state.update { it.toggled(item.key) }
        } else {
            launchSafely {
                library.remember(item)
                state.update { it.copy(openedEntry = item.key) }
            }
        }
    }

    private fun add(items: List<CatalogItem>) {
        if (items.isEmpty()) return

        launchSafely {
            val picks = library.add(items)

            if (picks == null) {
                done(items = items, notice = SourceNotice.ADDED)
            } else {
                state.update { it.copy(categoryPick = SourceCategoryPick(items = items, picks = picks)) }
            }
        }
    }

    private fun openCategories(items: List<CatalogItem>) {
        launchSafely {
            val picks = library.categoryPicks(items)

            state.update {
                it.copy(categoryPick = SourceCategoryPick(items = items, picks = picks, isAdding = false))
            }
        }
    }

    private fun pickCategories(change: CategoryChange) {
        val pick = state.value.categoryPick ?: return
        val isNew = pick.isAdding || state.value.picks.none { entry -> entry.isInLibrary }

        state.update { it.copy(categoryPick = null) }

        if (change.isEmpty && !pick.isAdding) return

        launchSafely {
            if (pick.isAdding) {
                library.addTo(items = pick.items, names = change.added)
            } else {
                library.setCategories(items = pick.items, change = change)
            }

            done(items = pick.items, notice = if (isNew) SourceNotice.ADDED else SourceNotice.CATEGORIES_SET)
        }
    }

    private fun done(
        items: List<CatalogItem>,
        notice: SourceNotice,
    ) {
        removal.forget(items.mapTo(mutableSetOf()) { item -> item.key })
        state.update { it.copy(notice = notice, selection = SourceSelection()) }
    }

    private fun confirmRemoval() {
        val keys = state.value.removal.mapTo(mutableSetOf()) { item -> item.key }

        if (keys.isEmpty()) return

        state.update { it.copy(removal = emptyList()) }
        launchSafely {
            removal.remove(keys)
            state.update { current ->
                current.copy(
                    notice = SourceNotice.REMOVED,
                    removals = current.removals + 1,
                    selection = SourceSelection(),
                )
            }
        }
    }

    private fun hideNotice() {
        removal.settle()
        state.update { it.copy(notice = null) }
    }

    // One address on each line; a work whose address the source cannot give is left out.
    private fun share(items: List<CatalogItem>) {
        val addresses = catalog?.workUrls ?: return

        launchSafely {
            val urls = items.mapNotNull { item -> addresses.urlOf(item) }

            if (urls.isNotEmpty()) state.update { it.copy(shareText = urls.joinToString("\n")) }
        }
    }
}

private fun SourceUiState.askedToRemove(picks: List<CatalogEntry>): SourceUiState =
    copy(removal = picks.filter { pick -> pick.isInLibrary }.items())

private fun List<CatalogEntry>.items(): List<CatalogItem> = map { entry -> entry.item }
