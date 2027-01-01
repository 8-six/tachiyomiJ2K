package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/** Opens the works of a source and moves them in and out of the library, as J2K does on a press and a long press. */
internal class WorkEditor(
    private val library: SourceLibrary,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(WorkState())
    private val removal = LibraryRemoval(library)
    private val logger = Logger.getLogger(WorkEditor::class.java.name)

    val state: StateFlow<WorkState> = _state.asStateFlow()

    fun onEvent(event: WorkEvent) {
        when (event) {
            is WorkEvent.Clicked -> {
                launchSafely {
                    library.remember(event.item)
                    _state.update { it.copy(opened = event.item.key) }
                }
            }

            WorkEvent.Opened -> {
                _state.update { it.copy(opened = null) }
            }

            is WorkEvent.LongClicked -> {
                longClick(event)
            }

            WorkEvent.RemovalConfirmed -> {
                confirmRemoval()
            }

            WorkEvent.RemovalDismissed -> {
                _state.update { it.copy(removal = null) }
            }

            WorkEvent.RemovalUndone -> {
                removal.taken()?.let { snapshot -> launchSafely { library.restore(snapshot) } }
            }

            is WorkEvent.CategoriesPicked -> {
                pickCategories(event.names)
            }

            WorkEvent.CategoryPickDismissed -> {
                _state.update { it.copy(categoryPick = null) }
            }

            WorkEvent.NoticeShown -> {
                settle()
                _state.update { it.copy(notice = null) }
            }
        }
    }

    /** The screen is gone, and with it the offer to undo. */
    fun settle() {
        removal.settle()
    }

    private fun longClick(event: WorkEvent.LongClicked) {
        val item = event.item

        launchSafely {
            if (item.key in library.keys().first()) {
                _state.update { it.copy(removal = item) }
            } else {
                add(item)
            }
        }
    }

    private suspend fun add(item: CatalogItem) {
        val picks = library.add(listOf(item))

        if (picks == null) {
            removal.forget(setOf(item.key))
            _state.update { it.copy(notice = SourceNotice.ADDED) }
        } else {
            _state.update { it.copy(categoryPick = SourceCategoryPick(items = listOf(item), picks = picks)) }
        }
    }

    private fun confirmRemoval() {
        val item = _state.value.removal ?: return

        _state.update { it.copy(removal = null) }
        launchSafely {
            removal.remove(setOf(item.key))
            _state.update { it.copy(notice = SourceNotice.REMOVED, removals = it.removals + 1) }
        }
    }

    private fun pickCategories(names: Set<String>) {
        val pick = _state.value.categoryPick ?: return

        _state.update { it.copy(categoryPick = null) }
        launchSafely {
            library.addTo(items = pick.items, names = names)
            removal.forget(pick.items.mapTo(mutableSetOf()) { item -> item.key })
            _state.update { it.copy(notice = SourceNotice.ADDED) }
        }
    }

    // The library may fail on a broken database; the screen stays usable.
    private fun launchSafely(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception, // Logged; the user can try again.
            ) {
                logger.log(Level.WARNING, "A library change failed", error)
            }
        }
    }
}
