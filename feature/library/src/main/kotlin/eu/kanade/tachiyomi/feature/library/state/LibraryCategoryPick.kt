package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.categoryTree

/** A row of J2K's "Move to categories": checked when every picked work is in it. */
@Immutable
data class LibraryCategoryPick(
    val name: String,
    val state: ToggleableState,
    /** How many works it holds now. */
    val count: Int = 0,
    /** How many parents up it sits, shown as J2K's indent in Edit categories. */
    val depth: Int = 0,
)

private const val MAX_DEPTH = 4

/** Every category in library order, checked by how many of the works of [keys] it holds. */
internal fun LibraryUiState.categoryPicks(keys: Set<WorkKey> = selectedKeys): List<LibraryCategoryPick> {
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

        LibraryCategoryPick(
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

/**
 * J2K's tri-state cycle: a row that started partly checked goes partly, checked, unchecked and back,
 * any other row flips between checked and unchecked.
 */
internal fun nextPickState(
    current: ToggleableState,
    initial: ToggleableState,
): ToggleableState =
    when (current) {
        ToggleableState.Indeterminate -> {
            ToggleableState.On
        }

        ToggleableState.On -> {
            ToggleableState.Off
        }

        ToggleableState.Off -> {
            if (initial == ToggleableState.Indeterminate) ToggleableState.Indeterminate else ToggleableState.On
        }
    }

/** Only the rows the user changed; a partly checked row left alone keeps each work as it was. */
internal fun categoryChange(
    initial: List<LibraryCategoryPick>,
    states: Map<String, ToggleableState>,
): LibraryCategoryChange {
    val changed = initial.filter { pick -> states[pick.name] != pick.state }

    return LibraryCategoryChange(
        added = changed.filter { pick -> states[pick.name] == ToggleableState.On }.mapTo(mutableSetOf()) { it.name },
        removed = changed.filter { pick -> states[pick.name] == ToggleableState.Off }.mapTo(mutableSetOf()) { it.name },
    )
}
