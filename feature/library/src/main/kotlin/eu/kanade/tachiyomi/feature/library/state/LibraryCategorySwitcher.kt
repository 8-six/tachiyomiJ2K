package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/**
 * J2K with "show all categories" off: the list holds one category and the category selector swaps it. [choices] are
 * the categories it can hold, [current] the one shown.
 */
@Immutable
data class LibraryCategorySwitcher(
    val choices: List<LibraryCategoryChoice>,
    val current: Int,
) {
    val currentId: Long
        get() = choices[current].id
}
