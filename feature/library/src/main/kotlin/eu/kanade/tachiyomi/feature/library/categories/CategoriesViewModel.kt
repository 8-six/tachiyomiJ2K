package eu.kanade.tachiyomi.feature.library.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.RemovedCategory
import eu.kanade.tachiyomi.core.preferences.Preferences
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
@Suppress("TooManyFunctions") // One handler per screen event.
@Inject
class CategoriesViewModel(
    private val categories: CategoryRepository,
    private val editing: LibraryEditingRepository,
    preferences: Preferences,
) : ViewModel() {
    private val rules = CategoryRulesStore(preferences)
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
            is CategoriesEvent.Opened -> {
                open(event)
            }

            is CategoriesEvent.Created -> {
                create(event)
            }

            is CategoriesEvent.Edited -> {
                edit(event)
            }

            is CategoriesEvent.Deleted -> {
                delete(event.id)
            }

            is CategoriesEvent.Reordered -> {
                reorder(event.ids)
            }

            is CategoriesEvent.SortRequested -> {
                sort(event.mode)
            }

            is CategoriesEvent.DeleteUndone -> {
                undo(event.noticeId)
            }

            is CategoriesEvent.NoticeDismissed -> {
                if (removed?.first == event.noticeId) removed = null
                _state.update { state ->
                    state.copy(notice = state.notice?.takeUnless { notice -> notice.id == event.noticeId })
                }
            }
        }
    }

    private suspend fun open(event: CategoriesEvent.Opened) {
        if (event.kind != kind) _state.update { state -> state.copy(kind = event.kind, isLoading = true) }
        reload()
    }

    private suspend fun create(event: CategoriesEvent.Created) {
        val name = event.name.trim()

        val isCreated = save { editing.createCategory(name = name, kind = kind) }
        val created =
            _state.value.categories.items
                .firstOrNull { row -> row.name == name }

        if (isCreated && created != null && event.details != created.details) {
            saveDetails(name = name, details = event.details)
        }

        if (isCreated && created != null) {
            val updated = rules.apply(id = created.id, before = _state.value.rules.flagsFor(null), after = event.flags)

            _state.update { state -> state.copy(rules = updated) }
        }
    }

    private suspend fun edit(event: CategoriesEvent.Edited) {
        val key = _state.value.categories.keyOf(kind = kind, id = event.id) ?: return
        val name = event.name.trim()
        val before = _state.value.rules.flagsFor(event.id)

        val isNamed = name == key.name || save { editing.renameCategory(key = key, newName = name) }

        val row =
            _state.value.categories.items
                .firstOrNull { item -> item.id == event.id }

        if (isNamed && row != null && row.details != event.details) saveDetails(name = name, details = event.details)

        if (isNamed) {
            val updated = rules.apply(id = event.id, before = before, after = event.flags)

            _state.update { state -> state.copy(rules = updated) }
        }
    }

    private suspend fun saveDetails(
        name: String,
        details: CategoryDetails,
    ) {
        editing.setCategoryDetails(key = CategoryKey(kind = kind, name = name), details = details)
        reload()
    }

    private suspend fun delete(id: Long) {
        val key = _state.value.categories.keyOf(kind = kind, id = id) ?: return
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

    private suspend fun sort(mode: CategorySortMode) {
        val records = categories.getCategories(kind)
        val orderedNames = CategorySorter.sorted(categories = records, mode = mode).map { record -> record.name }

        if (editing.reorderCategories(kind = kind, orderedNames = orderedNames)) {
            reload(notice = CategoriesNotice.Sorted(id = nextNoticeId++))
        } else {
            reload()
        }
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

    private suspend fun save(write: suspend () -> Boolean): Boolean {
        val isSaved = write()

        reload(notice = if (isSaved) _state.value.notice else CategoriesNotice.NameTaken(id = nextNoticeId++))

        return isSaved
    }

    private suspend fun reload(notice: CategoriesNotice? = _state.value.notice) {
        val records = categories.getCategories(kind).associateBy { record -> record.name }
        val rows =
            categories
                .getLibraryCategories(kind)
                .sortedBy { category -> category.order }
                .map { category ->
                    val record = records[category.name]

                    CategoryRow(
                        id = category.id,
                        name = category.name,
                        details =
                            CategoryDetails(
                                parentName = record?.parentName,
                                trackerStatus = record?.trackerStatus ?: 0,
                                updateInterval = record?.updateInterval ?: 0,
                            ),
                    )
                }

        _state.update { state ->
            state.copy(
                categories = CategoryRows(rows).withDepths(),
                isLoading = false,
                rules = rules.read(),
                notice = notice,
            )
        }
    }
}
