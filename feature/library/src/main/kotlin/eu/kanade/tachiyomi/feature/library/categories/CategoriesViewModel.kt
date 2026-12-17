package eu.kanade.tachiyomi.feature.library.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.RemovedCategory
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * J2K's Edit categories: create, rename, reorder and delete the categories of one kind. A deleted
 * category comes back whole with Undo while its snackbar shows.
 */
@Inject
class CategoriesViewModel(
    private val categories: CategoryRepository,
    private val editing: LibraryEditingRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CategoriesUiState())
    private val events = Channel<CategoriesEvent>(Channel.UNLIMITED)
    private var removed: Pair<Long, RemovedCategory>? = null
    private var nextNoticeId = 0L

    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

    private val kind get() = _state.value.kind

    init {
        viewModelScope.launch {
            for (event in events) {
                process(event)
            }
        }
    }

    fun onEvent(event: CategoriesEvent) {
        events.trySend(event)
    }

    private suspend fun process(event: CategoriesEvent) {
        when (event) {
            is CategoriesEvent.Opened -> open(event)
            is CategoriesEvent.Created -> save { editing.createCategory(name = event.name.trim(), kind = kind) }
            is CategoriesEvent.Renamed -> rename(event)
            is CategoriesEvent.Deleted -> delete(event.id)
            is CategoriesEvent.Reordered -> reorder(event.ids)
            is CategoriesEvent.DeleteUndone -> undo(event.noticeId)
            is CategoriesEvent.NoticeDismissed -> dismiss(event.noticeId)
        }
    }

    private suspend fun open(event: CategoriesEvent.Opened) {
        if (event.kind != kind) _state.update { state -> state.copy(kind = event.kind, isLoading = true) }
        reload()
    }

    private suspend fun rename(event: CategoriesEvent.Renamed) {
        val key = keyOf(event.id) ?: return

        save { editing.renameCategory(key = key, newName = event.name.trim()) }
    }

    private suspend fun delete(id: Long) {
        val key = keyOf(id) ?: return
        val category = editing.removeCategory(key) ?: return reload()
        val noticeId = nextNoticeId++

        removed = noticeId to category
        reload(notice = CategoriesNotice.Deleted(id = noticeId))
    }

    private suspend fun reorder(ids: List<Long>) {
        val byId =
            _state.value.categories.items
                .associateBy { row -> row.id }

        val names = ids.mapNotNull { id -> byId[id]?.name }

        // Show the new order at once; the saved one replaces it, or the old one comes back on failure.
        _state.update { state -> state.copy(categories = CategoryRows(ids.mapNotNull { id -> byId[id] })) }
        editing.reorderCategories(kind = kind, orderedNames = names)
        reload()
    }

    private suspend fun undo(noticeId: Long) {
        val category = removed?.takeIf { (id, _) -> id == noticeId }?.second ?: return

        removed = null

        if (editing.restoreCategory(category)) {
            reload(notice = null)
        } else {
            reload(notice = CategoriesNotice.NameTaken(id = nextNoticeId++))
        }
    }

    private fun dismiss(noticeId: Long) {
        if (removed?.first == noticeId) removed = null
        _state.update { state -> state.copy(notice = state.notice?.takeUnless { it.id == noticeId }) }
    }

    private suspend fun save(write: suspend () -> Boolean) {
        val isSaved = write()

        reload(notice = if (isSaved) _state.value.notice else CategoriesNotice.NameTaken(id = nextNoticeId++))
    }

    private fun keyOf(id: Long): CategoryKey? =
        _state.value.categories.items
            .firstOrNull { row -> row.id == id }
            ?.let { row -> CategoryKey(kind = kind, name = row.name) }

    private suspend fun reload(notice: CategoriesNotice? = _state.value.notice) {
        val rows =
            categories
                .getLibraryCategories(kind)
                .sortedBy { category -> category.order }
                .map { category -> CategoryRow(id = category.id, name = category.name) }

        _state.update { state ->
            state.copy(
                categories = CategoryRows(rows),
                isLoading = false,
                notice = notice,
            )
        }
    }
}
