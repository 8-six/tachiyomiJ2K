package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.UnreadFilter

/** Value of a filter group with nothing picked. */
const val NO_FILTER_CHOICE = -1

/**
 * One entry of the filter menu, which a tap turns on, a second one inverts and a third one turns off.
 *
 * Choice 0 is the first label (`Unread`, `Downloaded`, ...) and choice 1 the second (`Read`, `Not
 * downloaded`, ...). The two unread groups share one filter, as J2K's `pref_filter_unread_key` does,
 * so picking in one clears the other.
 */
enum class LibraryFilterGroup {
    UNREAD_PROGRESS,
    UNREAD,
    DOWNLOADED,
    COMPLETED,
    BOOKMARKED,
    TRACKED,
    ;

    // "In progress" is what the menu offers first of the two that split the unread works.
    private val firstChoice: Int
        get() = if (this == UNREAD_PROGRESS) 1 else 0

    /** Whether [filter] holds the second choice of this group in the menu, the opposite of what it offers first. */
    fun isInvertedIn(filter: LibraryFilter): Boolean =
        choiceIn(filter).let { choice -> choice != NO_FILTER_CHOICE && choice != firstChoice }

    /** The choice whose name the menu shows: the picked one, or else the one a tap picks. */
    fun shownChoiceIn(filter: LibraryFilter): Int =
        choiceIn(filter).takeIf { choice -> choice != NO_FILTER_CHOICE } ?: firstChoice

    /** [filter] after a tap on this entry of the menu. */
    fun next(filter: LibraryFilter): LibraryFilter =
        pick(
            filter = filter,
            choice =
                when (choiceIn(filter)) {
                    NO_FILTER_CHOICE -> firstChoice
                    firstChoice -> 1 - firstChoice
                    else -> NO_FILTER_CHOICE
                },
        )

    /** The picked choice in [filter], or [NO_FILTER_CHOICE]. */
    fun choiceIn(filter: LibraryFilter): Int =
        when (this) {
            UNREAD_PROGRESS -> UnreadProgressChoices.indexOf(filter.unread)
            UNREAD -> UnreadChoices.indexOf(filter.unread)
            DOWNLOADED -> StateChoices.indexOf(filter.downloaded)
            COMPLETED -> StateChoices.indexOf(filter.completed)
            BOOKMARKED -> StateChoices.indexOf(filter.bookmarked)
            TRACKED -> StateChoices.indexOf(filter.tracked)
        }

    /** [filter] with [choice] picked, or with this group cleared for [NO_FILTER_CHOICE]. */
    fun pick(
        filter: LibraryFilter,
        choice: Int,
    ): LibraryFilter {
        // Clearing a group that holds nothing must not clear the unread filter of its sibling.
        if (choice == NO_FILTER_CHOICE && choiceIn(filter) == NO_FILTER_CHOICE) return filter

        val state = StateChoices.getOrElse(choice) { FilterState.IGNORE }

        return when (this) {
            UNREAD_PROGRESS -> filter.copy(unread = UnreadProgressChoices.getOrElse(choice) { UnreadFilter.IGNORE })

            UNREAD -> filter.copy(unread = UnreadChoices.getOrElse(choice) { UnreadFilter.IGNORE })

            DOWNLOADED -> filter.copy(downloaded = state)

            COMPLETED -> filter.copy(completed = state)

            BOOKMARKED -> filter.copy(bookmarked = state)

            // J2K forgets the tracker picked with the filter once the filter goes off.
            TRACKED -> filter.copy(tracked = state, trackerId = filter.trackerId.takeIf { state != FilterState.IGNORE })
        }
    }
}

private val UnreadProgressChoices = listOf(UnreadFilter.UNREAD_AND_UNSTARTED, UnreadFilter.UNREAD_AND_STARTED)
private val UnreadChoices = listOf(UnreadFilter.INCLUDE, UnreadFilter.EXCLUDE)
private val StateChoices = listOf(FilterState.INCLUDE, FilterState.EXCLUDE)
