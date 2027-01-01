package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.state.ToggleableState

/** A row of [TachiCategorySheet]: partly checked when only some of the works it opens for are in the category. */
@Immutable
data class CategoryPick(
    val name: String,
    val state: ToggleableState = ToggleableState.Off,
    /** How many works it holds now, where the screen knows it. */
    val count: Int? = null,
    /** How many parents up it sits, shown as J2K's indent in Edit categories. */
    val depth: Int = 0,
)

/** The names of the rows that are fully checked. */
fun Map<String, ToggleableState>.checkedNames(): Set<String> =
    filterValues { state -> state == ToggleableState.On }.keys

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
