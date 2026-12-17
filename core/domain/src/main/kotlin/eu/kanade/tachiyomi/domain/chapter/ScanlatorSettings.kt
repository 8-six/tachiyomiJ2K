package eu.kanade.tachiyomi.domain.chapter

import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge
import eu.kanade.tachiyomi.domain.library.SmartMergeMode

/**
 * A work's scanlator choices, as J2K stores them in `filtered_scanlators`, `scanlator_priority` and
 * `smart_merge_mode`.
 */
data class ScanlatorSettings(
    val hidden: Set<String> = emptySet(),
    val priority: List<String> = emptyList(),
    val mergeMode: SmartMergeMode = SmartMergeMode.FOLLOW_GLOBAL,
) {
    /** `filtered_scanlators`: the hidden groups sorted and joined as J2K's `ChapterUtil.getScanlatorString`. */
    val storedHidden: String?
        get() = if (hidden.isEmpty()) null else hidden.sorted().joinToString(SEPARATOR)

    val storedPriority: String?
        get() = if (priority.isEmpty()) null else priority.joinToString(SEPARATOR)

    val storedMergeMode: Int
        get() =
            when (mergeMode) {
                SmartMergeMode.FOLLOW_GLOBAL -> 0
                SmartMergeMode.ENABLED -> 1
                SmartMergeMode.DISABLED -> 2
            }

    companion object {
        private const val SEPARATOR = " & "

        fun fromStored(
            hidden: String?,
            priority: String?,
            mergeMode: Int,
        ): ScanlatorSettings =
            ScanlatorSettings(
                hidden = LibrarySmartMerge.scanlators(hidden).toSet(),
                priority = LibrarySmartMerge.priority(priority),
                mergeMode = SmartMergeMode.fromStored(mergeMode),
            )
    }
}

/**
 * Applies the sheet's [edit] over the groups the work's chapters name, [all]. As in J2K at least one group stays
 * shown: hiding every group, or naming only groups the work no longer has, hides none.
 */
fun ScanlatorSettings.edited(
    edit: ScanlatorEdit,
    all: Set<String>,
): ScanlatorSettings {
    val shownHidden = edit.hidden.filterTo(mutableSetOf()) { name -> name in all }

    return ScanlatorSettings(
        hidden = shownHidden.takeIf { names -> names.size < all.size }.orEmpty(),
        priority = edit.priority ?: priority,
        mergeMode = edit.mergeMode,
    )
}
