package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * The colors already read from covers, so a page opened again has its own from the first frame. Kept while the app
 * runs; used on the main thread only.
 */
@Inject
@SingleIn(AppScope::class)
class CoverAccents {
    private val accents = mutableMapOf<EntryCover, Int>()

    operator fun get(cover: EntryCover): Int? = accents[cover]

    operator fun set(
        cover: EntryCover,
        accent: Int,
    ) {
        accents[cover] = accent
    }
}
