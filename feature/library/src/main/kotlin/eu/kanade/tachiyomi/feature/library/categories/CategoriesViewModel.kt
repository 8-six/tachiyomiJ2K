package eu.kanade.tachiyomi.feature.library.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.RemovedCategory
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.library.state.sharedCategories
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * J2K's Edit categories: create, rename, reorder and delete the categories, each one for manga and novels alike. A
 * deleted category comes back whole with Undo while its snackbar shows.
 */
@Suppress("TooManyFunctions") // One handler per screen event.
@Inject
class CategoriesViewModel(
    private val categories: CategoryRepository,
    private val library: LibraryRepository,
    editing: LibraryEditingRepository,
    preferences: Preferences,
) : ViewModel() {
    private val editing = editing.shared
    private val rules = CategoryRulesStore(preferences)
    private val _state = MutableStateFlow(CategoriesUiState())
    private val events = Channel<CategoriesEvent>(Channel.UNLIMITED)
    private var removed: Pair<Long, List<RemovedCategory>>? = null
    private var nextNoticeId = 0L

    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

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
            CategoriesEvent.Opened -> {
                reload()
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

    private suspend fun create(event: CategoriesEvent.Created) {
        val name = event.name.trim()

        val isCreated = save { editing.create(name) }
        val created =
            _state.value.categories.items
                .firstOrNull { row -> row.name == name }

        if (isCreated && created != null && event.details != created.details) {
            saveDetails(name = name, details = event.details)
        }

        if (isCreated && created != null) {
            val updated =
                rules.apply(ids = created.ids, before = _state.value.rules.flagsFor(emptySet()), after = event.flags)

            _state.update { state -> state.copy(rules = updated) }
        }
    }

    private suspend fun edit(event: CategoriesEvent.Edited) {
        val edited = rowOf(event.id) ?: return
        val name = event.name.trim()
        val before = _state.value.rules.flagsFor(edited.ids)

        val isNamed = name == edited.name || save { editing.rename(name = edited.name, newName = name) }

        if (isNamed && edited.details != event.details) saveDetails(name = name, details = event.details)

        if (isNamed) {
            val updated = rules.apply(ids = edited.ids, before = before, after = event.flags)

            _state.update { state -> state.copy(rules = updated) }
        }
    }

    private suspend fun saveDetails(
        name: String,
        details: CategoryDetails,
    ) {
        editing.setDetails(name = name, details = details)
        reload()
    }

    private suspend fun delete(id: Long) {
        val row = rowOf(id) ?: return
        val category = editing.remove(row.name).ifEmpty { return reload() }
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
        editing.reorder(names)
        reload()
    }

    private suspend fun sort(mode: CategorySortMode) {
        val records = categories.getCategories().distinctBy { record -> record.name.lowercase() }
        val orderedNames = CategorySorter.sorted(categories = records, mode = mode).map { record -> record.name }

        if (editing.reorder(orderedNames)) {
            reload(notice = CategoriesNotice.Sorted(id = nextNoticeId++))
        } else {
            reload()
        }
    }

    private suspend fun undo(noticeId: Long) {
        val category = removed?.takeIf { (id, _) -> id == noticeId }?.second ?: return

        removed = null

        if (editing.restore(category)) {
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
        val records = categories.getCategories().associateBy { record -> record.name.lowercase() }
        val works =
            library.getLibraryEntries().groupBy { entry -> entry.details.category?.id }.mapValues { (_, entries) ->
                entries.distinctBy { entry -> entry.key }.size
            }

        val manga = categories.getLibraryCategories(MediaKind.MANGA)
        val novels = categories.getLibraryCategories(MediaKind.NOVEL)
        val novelIds = novels.mapTo(mutableSetOf()) { category -> category.id }
        val rows =
            sharedCategories(manga = manga, novels = novels).map { category ->
                val record = records[category.name.lowercase()]
                val (ofNovels, ofManga) = category.ids.partition { id -> id in novelIds }

                CategoryRow(
                    id = category.id,
                    name = category.name,
                    ids = category.ids,
                    mangaCount = ofManga.sumOf { id -> works[id] ?: 0 },
                    novelCount = ofNovels.sumOf { id -> works[id] ?: 0 },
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

    private fun rowOf(id: Long): CategoryRow? =
        _state.value.categories.items
            .firstOrNull { row -> row.id == id }
}
