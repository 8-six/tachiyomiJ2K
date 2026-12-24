package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.WorkBulkEdit
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest

sealed interface LibraryEvent {
    sealed interface ImportEvent : LibraryEvent

    sealed interface LoadEvent : LibraryEvent

    sealed interface PreferencesEvent : LibraryEvent

    sealed interface SelectionEvent : LibraryEvent

    sealed interface SearchEvent : LibraryEvent

    sealed interface QueryEvent : LibraryEvent

    sealed interface DisplayEvent : LibraryEvent

    sealed interface CollapseEvent : LibraryEvent

    /** Picking entries for J2K's selection mode; a long press starts it. */
    sealed interface BulkEvent : LibraryEvent

    /** J2K's library update from the pull or a section header's refresh button. */
    sealed interface UpdateEvent : LibraryEvent

    /** Opens another screen; the library screen sends these on and the ViewModel ignores them. */
    sealed interface NavigationEvent : LibraryEvent

    /** J2K's "Add/Edit categories" in the Categories tab of the display options. */
    data object EditCategoriesClicked : NavigationEvent

    /** J2K's long press or left swipe on a category header: that category's "Manage category" dialog. */
    data class EditCategoryClicked(
        val categoryId: Long,
    ) : NavigationEvent

    /** J2K's settings button in the display options: opens Settings > Library. */
    data object LibrarySettingsClicked : NavigationEvent

    /** J2K's selection "Migrate"; the screen ends the selection and opens migration for [keys]. */
    data class MigrateClicked(
        val keys: List<WorkKey>,
    ) : NavigationEvent

    /** J2K's play button on a cover: the screen opens the reader at the work's next unread chapter. */
    data class StartReadingClicked(
        val key: WorkKey,
    ) : NavigationEvent

    /** The pull: updates the shown category, or the whole library while every category shows. */
    data object UpdateRequested : UpdateEvent

    /** The update that runs now changed, or ended when [request] is null; the headers show it. */
    data class UpdateRunChanged(
        val request: LibraryUpdateRequest?,
    ) : UpdateEvent

    /** A section header's refresh button; [name] is the title the header shows, for the snackbar. */
    data class SectionUpdateRequested(
        val section: LibraryGroupKey,
        val name: String,
    ) : UpdateEvent

    data class EntrySelectionToggled(
        val key: WorkKey,
    ) : BulkEvent

    /** J2K's long press while selecting: every entry between the last pick and this one. */
    data class EntryRangeSelected(
        val key: WorkKey,
    ) : BulkEvent

    /** The section header's circle: picks every entry of the section, or drops them all. */
    data class SectionSelectionToggled(
        val section: LibraryGroupKey,
    ) : BulkEvent

    data object AllSelected : BulkEvent

    data object SelectionInverted : BulkEvent

    data object SelectionCleared : BulkEvent

    /** What the selection does to the picked works, and its snackbar. */
    sealed interface ActionEvent : LibraryEvent

    data class SelectionMarkedRead(
        val isRead: Boolean,
    ) : ActionEvent

    /** J2K's "Move to categories"; [movedTo] names the one category the works end in, for the snackbar. */
    data class SelectionCategoriesSet(
        val change: LibraryCategoryChange,
        val movedTo: String?,
    ) : ActionEvent

    /** J2K's "New category" on its category sheet; it is saved at once, whatever the sheet does after. */
    data class CategoryCreated(
        val key: CategoryKey,
    ) : ActionEvent

    /** J2K's "Remove": the downloads always, and the works too when [isFromLibrary]. */
    data class SelectionRemoved(
        val isFromLibrary: Boolean,
    ) : ActionEvent

    data object SelectionDownloaded : ActionEvent

    /** J2K's selection "Edit" and "Share", and the bulk edit dialog they open. */
    sealed interface EditEvent : ActionEvent

    /** J2K's selection "Edit": opens the bulk edit with what the picked works share. */
    data object SelectionEditClicked : EditEvent

    /** The bulk edit is ready to show, filled from the picked works. */
    data class BulkEditOpened(
        val form: LibraryBulkEditForm,
    ) : EditEvent

    /** A pick, chip or reset changed in the open bulk edit. */
    data class BulkEditChanged(
        val form: LibraryBulkEditForm,
    ) : EditEvent

    data object BulkEditDismissed : EditEvent

    /** Save in the bulk edit: [edit] goes to every picked work, with Undo. */
    data class SelectionEdited(
        val edit: WorkBulkEdit,
    ) : EditEvent

    /** J2K's selection "Share": the picked works' web addresses go to the share sheet. */
    data object SelectionShared : EditEvent

    /** The addresses to share, one a line; the screen opens the share sheet once. */
    data class ShareReady(
        val text: String,
    ) : EditEvent

    data object ShareHandled : EditEvent

    data class NoticePosted(
        val notice: LibraryNotice,
    ) : ActionEvent

    /** The snackbar's action was pressed: Undo, or Cancel for an update. */
    data class NoticeUndone(
        val notice: LibraryNotice,
    ) : ActionEvent

    data class NoticeDismissed(
        val notice: LibraryNotice,
    ) : ActionEvent

    data class ImportPicked(
        val uri: String,
    ) : ImportEvent

    data object ImportStatusDismissed : ImportEvent

    data class ImportFinished(
        val status: LibraryImportStatus,
    ) : ImportEvent

    data class LoadFailed(
        val error: LibraryLoadError,
    ) : LoadEvent

    data object RetryRequested : LoadEvent

    data object Resumed : LoadEvent

    data class DataLoaded(
        val content: LibraryContentData,
        val snapshot: LibraryPreferenceSnapshot,
        val selectedMangaCategoryId: Long?,
        val selectedNovelCategoryId: Long?,
    ) : LoadEvent

    /** A read the loader finished; the preferences that go with it are read when it is applied. */
    data class EntriesRead(
        val read: LibraryEntriesRead,
    ) : LoadEvent

    data class StreamEntries(
        val entries: List<LibraryEntry>,
    ) : LoadEvent

    data object PreferencesChanged : PreferencesEvent

    data object FilterTutorialDismissed : PreferencesEvent

    data class PreferencesLoaded(
        val snapshot: LibraryPreferenceSnapshot,
        val selectedMangaCategoryId: Long?,
        val selectedNovelCategoryId: Long?,
    ) : PreferencesEvent

    /** Opens J2K's filtered library on [scope], with [query] in the search. */
    data class ScopeOpened(
        val scope: LibraryScope,
        val query: String,
    ) : SelectionEvent

    data class KindSelected(
        val kind: MediaKind,
    ) : SelectionEvent

    data class CategorySelected(
        val categoryId: Long?,
    ) : SelectionEvent

    /** The list of every category came to rest on this one, null for the default one. */
    data class CategoryReached(
        val categoryId: Long?,
    ) : SelectionEvent

    data class SearchQueryChanged(
        val query: String,
    ) : SearchEvent

    data class SearchSubmitted(
        val query: String,
    ) : SearchEvent

    data object SearchCleared : SearchEvent

    data class SearchSuggestionChanged(
        val suggestion: String?,
    ) : SearchEvent

    data object SearchHistoryCleared : SearchEvent

    data class FilterChanged(
        val filter: LibraryFilter,
    ) : QueryEvent

    data object FilterReset : QueryEvent

    data class FilterOrderChanged(
        val order: List<LibraryFilterItem>,
    ) : QueryEvent

    data class SortingChanged(
        val sorting: LibrarySorting,
    ) : QueryEvent

    /** A category picked its own sort from its header; other sections change the library sort. */
    data class CategorySortChanged(
        val categoryId: Long,
        val sorting: LibrarySorting,
    ) : QueryEvent

    /** A drag left [keys] as the category's manual order, which also switches it to drag and drop. */
    data class CategoryRearranged(
        val categoryId: Long,
        val keys: List<WorkKey>,
    ) : QueryEvent

    /**
     * A drag left [key] in another category. [keys] is the new category's order on screen, kept
     * when that category is in manual order; [fromKeys] is the old one's order before the move.
     */
    data class EntryMovedToCategory(
        val key: WorkKey,
        val fromCategoryId: Long,
        val toCategoryId: Long,
        val keys: List<WorkKey>,
        val fromKeys: List<WorkKey>,
    ) : QueryEvent

    data class GroupingChanged(
        val grouping: LibraryGrouping,
    ) : QueryEvent

    data class BadgeSettingsChanged(
        val settings: LibraryBadgeSettings,
    ) : QueryEvent

    data class DisplaySettingsChanged(
        val settings: LibraryDisplaySettings,
    ) : DisplayEvent

    data class LayoutSelected(
        val layout: LibraryLayout,
    ) : DisplayEvent

    data class GridSizeChanged(
        val size: Float,
    ) : DisplayEvent

    data class UniformGridChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class StaggeredGridChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class OutlineOnCoversChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class CompactGridAuthorsChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class CategoryItemCountChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class ShowEmptyCategoriesFilteringChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class SearchSuggestionsChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class CollapsedDynamicAtBottomChanged(
        val isEnabled: Boolean,
    ) : DisplayEvent

    data class CoverRatioChanged(
        val workId: Long,
        val ratio: Float?,
    ) : DisplayEvent

    data class CoverColorsChanged(
        val workId: Long,
        val colors: LibraryCoverColors?,
    ) : DisplayEvent

    data class CategoryCollapsedToggled(
        val categoryId: Long,
    ) : CollapseEvent

    data class DynamicGroupCollapsedToggled(
        val collapseKey: String,
    ) : CollapseEvent

    data class AllSectionsCollapsedChanged(
        val isCollapsed: Boolean,
    ) : CollapseEvent
}

/** The move that puts the entry back in its old category, in its old place there. */
fun LibraryEvent.EntryMovedToCategory.undone(): LibraryEvent.EntryMovedToCategory =
    copy(fromCategoryId = toCategoryId, toCategoryId = fromCategoryId, keys = fromKeys, fromKeys = keys)
