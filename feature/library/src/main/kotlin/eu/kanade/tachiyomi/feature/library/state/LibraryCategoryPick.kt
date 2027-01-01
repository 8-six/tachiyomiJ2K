package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.domain.library.categoryTree

private const val MAX_DEPTH = 4

/** Every category in library order, checked by how many of the works of [keys] it holds. */
internal fun LibraryUiState.categoryPicks(keys: Set<WorkKey> = selectedKeys): List<CategoryPick> {
    val data = content ?: return emptyList()
    val holders =
        data.entries
            .groupBy { entry -> entry.details.category?.id }
            .mapValues { (_, entries) -> entries.mapTo(mutableSetOf()) { entry -> entry.key } }

    return categoryTree(
        items = data.categories,
        name = { category -> category.name },
        parentName = { category -> category.parentName },
    ).map { node ->
        val held = holders[node.item.id].orEmpty()

        CategoryPick(
            name = node.item.name,
            state =
                when (keys.count { key -> key in held }) {
                    0 -> ToggleableState.Off
                    keys.size -> ToggleableState.On
                    else -> ToggleableState.Indeterminate
                },
            count = held.size,
            depth = node.depth.coerceAtMost(MAX_DEPTH),
        )
    }
}

/** Only the rows the user changed; a partly checked row left alone keeps each work as it was. */
internal fun categoryChange(
    initial: List<CategoryPick>,
    states: Map<String, ToggleableState>,
): LibraryCategoryChange {
    val opening = initial.associate { pick -> pick.name to pick.state }
    val changed = states.filter { (name, state) -> state != opening[name] ?: ToggleableState.Off }

    return LibraryCategoryChange(
        added = changed.filterValues { state -> state == ToggleableState.On }.keys,
        removed = changed.filterValues { state -> state == ToggleableState.Off }.keys,
    )
}
