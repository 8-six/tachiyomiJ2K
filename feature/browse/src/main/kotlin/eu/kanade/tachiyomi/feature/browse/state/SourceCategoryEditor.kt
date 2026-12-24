package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * J2K's `SourceCategoriesDialog` without the dialogs. Browse and global search each limit their list with their own
 * [active] preference and share the categories.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SourceCategoryEditor(
    preferences: Preferences,
    private val active: Preference<String>,
    sources: BrowseSources,
) {
    private val categories = SourceCategories(preferences)
    private val page = MutableStateFlow<SourceCategoryPage?>(null)

    // Only the editor lists sources, so nothing else waits for them or fails with them.
    private val editable: Flow<List<BrowseSource>> =
        page
            .map { shown -> shown is SourceCategoryPage.Editing }
            .distinctUntilChanged()
            .flatMapLatest { isEditing -> if (isEditing) sources.sources else flowOf(emptyList()) }

    val state: Flow<SourceCategoryState> =
        combine(
            flow = categories.changes(),
            flow2 = active.changes(),
            flow3 = editable,
            flow4 = preferences.enabledLanguages().changes(),
            flow5 = page,
        ) { all, activeName, installed, languages, shown ->
            SourceCategoryState(
                names = all.keys.sorted(),
                active = activeName.takeIf { name -> name in all }.orEmpty(),
                sources =
                    installed
                        .filter { source -> source.language in languages || source.isLocal }
                        .sortedBy { source -> "(${source.language}) ${source.name}" },
                page = shown,
            )
        }

    /** The ids the list is limited to, null for every source. */
    val activeIds: Flow<Set<Long>?> =
        combine(flow = categories.changes(), flow2 = active.changes()) { all, name -> all.idsOf(name) }

    @Suppress("CyclomaticComplexMethod") // One flat branch per event; each step has its own function.
    fun onEvent(event: SourceCategoryEvent) {
        when (event) {
            // J2K opens the manager when there is no category to pick yet.
            SourceCategoryEvent.PickerOpened -> {
                page.value =
                    if (categories.all().isEmpty()) SourceCategoryPage.Manager else SourceCategoryPage.Picker
            }

            is SourceCategoryEvent.Picked -> {
                active.set(event.name)
                page.value = null
            }

            SourceCategoryEvent.ManagerOpened -> {
                page.value = SourceCategoryPage.Manager
            }

            SourceCategoryEvent.NewClicked -> {
                page.value = SourceCategoryPage.Naming
            }

            is SourceCategoryEvent.Named -> {
                name(event.name.trim())
            }

            is SourceCategoryEvent.EditClicked -> {
                edit(event.name)
            }

            is SourceCategoryEvent.MemberToggled -> {
                page.update { shown -> shown.toggled(event.sourceId) }
            }

            SourceCategoryEvent.Saved -> {
                save()
            }

            SourceCategoryEvent.DeleteClicked -> {
                page.update { shown ->
                    (shown as? SourceCategoryPage.Editing)?.run { SourceCategoryPage.Deleting(name) } ?: shown
                }
            }

            SourceCategoryEvent.DeleteConfirmed -> {
                delete()
            }

            SourceCategoryEvent.Dismissed -> {
                page.update { shown -> shown?.previous() }
            }
        }
    }

    private fun name(name: String) {
        if (name.isEmpty() || name in categories.all()) return

        page.value = SourceCategoryPage.Editing(name = name, memberIds = emptySet(), isNew = true)
    }

    private fun edit(name: String) {
        val memberIds = categories.all()[name] ?: return

        page.value = SourceCategoryPage.Editing(name = name, memberIds = memberIds, isNew = false)
    }

    private fun save() {
        val edited = page.value as? SourceCategoryPage.Editing ?: return

        categories.save(categories.all() + (edited.name to edited.memberIds))
        page.value = SourceCategoryPage.Picker
    }

    // Cancel and back return to the page before, and close only from the first one.
    private fun SourceCategoryPage.previous(): SourceCategoryPage? =
        when (this) {
            SourceCategoryPage.Picker -> {
                null
            }

            SourceCategoryPage.Manager -> {
                SourceCategoryPage.Picker.takeIf { categories.all().isNotEmpty() }
            }

            SourceCategoryPage.Naming, is SourceCategoryPage.Editing -> {
                SourceCategoryPage.Manager
            }

            is SourceCategoryPage.Deleting -> {
                SourceCategoryPage.Editing(name = name, memberIds = categories.all()[name].orEmpty(), isNew = false)
            }
        }

    private fun delete() {
        val deleted = page.value as? SourceCategoryPage.Deleting ?: return

        categories.save(categories.all() - deleted.name)
        page.value = SourceCategoryPage.Manager
    }
}

private fun SourceCategoryPage?.toggled(sourceId: Long): SourceCategoryPage? =
    if (this is SourceCategoryPage.Editing) {
        copy(memberIds = if (sourceId in memberIds) memberIds - sourceId else memberIds + sourceId)
    } else {
        this
    }
