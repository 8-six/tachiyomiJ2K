package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.categoryTree

/** A row of J2K's "Move to categories": checked when every picked work of its kind is in it. */
@Immutable
data class LibraryCategoryPick(
    val key: CategoryKey,
    val state: ToggleableState,
    /** How many parents up it sits, shown as J2K's indent in Edit categories. */
    val depth: Int = 0,
)

private const val MAX_DEPTH = 4

/** The categories of each kind among the picked works, in library order, with how many hold them. */
internal fun LibraryUiState.categoryPicks(): LibraryCategoryPicks {
    val data = content ?: return LibraryCategoryPicks()
    val memberships =
        data.entries
            .asSequence()
            .filter { entry -> entry.key in selectedKeys }
            .groupBy(keySelector = { entry -> entry.key }, valueTransform = { entry -> entry })
            .values

    val picks =
        MediaKind.entries.flatMap { kind ->
            val works = memberships.filter { entries -> entries.first().kind == kind }
            val categories = if (kind == MediaKind.MANGA) data.mangaCategories else data.novelCategories

            if (works.isEmpty()) {
                emptyList()
            } else {
                val depths =
                    categoryTree(
                        items = categories,
                        name = { category -> category.name },
                        parentName = { category -> category.parentName },
                    ).associate { node -> node.item.id to node.depth.coerceAtMost(MAX_DEPTH) }

                categories.map { category ->
                    val holding =
                        works.count { entries -> entries.any { entry -> entry.details.category?.id == category.id } }

                    val state =
                        when (holding) {
                            0 -> ToggleableState.Off
                            works.size -> ToggleableState.On
                            else -> ToggleableState.Indeterminate
                        }

                    LibraryCategoryPick(
                        key = CategoryKey(kind = kind, name = category.name),
                        state = state,
                        depth = depths[category.id] ?: 0,
                    )
                }
            }
        }

    val kinds = MediaKind.entries.filter { kind -> memberships.any { entries -> entries.first().kind == kind } }

    return LibraryCategoryPicks(items = picks, kinds = kinds)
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
    initial: LibraryCategoryPicks,
    states: Map<CategoryKey, ToggleableState>,
): LibraryCategoryChange {
    val changed = initial.items.filter { pick -> states[pick.key] != pick.state }

    return LibraryCategoryChange(
        added = changed.filter { pick -> states[pick.key] == ToggleableState.On }.mapTo(mutableSetOf()) { it.key },
        removed = changed.filter { pick -> states[pick.key] == ToggleableState.Off }.mapTo(mutableSetOf()) { it.key },
    )
}
