package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * The part of a [width] by [height] page that is drawn: its cropped [bounds] when there are any, then the [side] half
 * of that, so a split page loses its borders before it is cut at the spine.
 */
fun pageRegion(
    width: Int,
    height: Int,
    bounds: ContentBounds?,
    side: PageSide?,
): ContentBounds {
    val area = bounds ?: ContentBounds(left = 0, top = 0, right = width, bottom = height)
    val middle = area.left + area.width / 2

    return area.copy(
        left = if (side == PageSide.RIGHT) middle else area.left,
        right = if (side == PageSide.LEFT) middle else area.right,
    )
}
