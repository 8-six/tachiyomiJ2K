package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/**
 * The bubble label of every chapter list item, built when first read: only a fast scroll or a drag shows one, and a
 * long work has thousands of them. A class of its own so Compose treats it as stable.
 */
@Immutable
internal class EntryScrollLabels(
    build: () -> List<EntryScrollBubble>,
) {
    val items: List<EntryScrollBubble> by lazy(LazyThreadSafetyMode.NONE, build)
}
