package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.state.ToggleableState

/** What the checks of a [TachiCategorySheet] change: categories to add the works to and to take them out of. */
@Immutable
data class CategoryChange(
    val added: Set<String>,
    val removed: Set<String>,
) {
    val isEmpty: Boolean get() = added.isEmpty() && removed.isEmpty()
}

/** Only the rows the user changed; a partly checked row left alone keeps each work as it was. */
fun List<CategoryPick>.changeTo(states: Map<String, ToggleableState>): CategoryChange {
    val opening = associate { pick -> pick.name to pick.state }
    val changed = states.filter { (name, state) -> state != opening[name] ?: ToggleableState.Off }

    return CategoryChange(
        added = changed.filterValues { state -> state == ToggleableState.On }.keys,
        removed = changed.filterValues { state -> state == ToggleableState.Off }.keys,
    )
}
