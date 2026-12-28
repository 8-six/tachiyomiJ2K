package eu.kanade.tachiyomi.feature.reader.shared.components

/** The edge of the screen a reader's bar rests on; [direction] is where it goes to leave, in heights of its own. */
enum class ReaderBarEdge(
    internal val direction: Int,
) {
    TOP(-1),
    BOTTOM(1),
}
