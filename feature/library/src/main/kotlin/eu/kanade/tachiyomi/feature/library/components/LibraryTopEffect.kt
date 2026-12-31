package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Keeps a list that is at its top there when other [sections] come over the first one, and starts at the top when
 * they all give way to others. A lazy list would stay on the same item, or the same index.
 */
@Suppress("UnstableCollections") // The ids of the sections, compared by value.
@Composable
internal fun LibraryTopEffect(
    sections: List<String>,
    scroller: LibraryScroller,
) {
    var previous by remember { mutableStateOf(sections) }

    // Before the new sections are laid out, so the scroller still tells where the old ones were.
    SideEffect {
        if (sections != previous) {
            if (!scroller.isBackwardScrollable || sections.none { id -> id in previous }) scroller.startAt(index = 0)

            previous = sections
        }
    }
}
