package eu.kanade.tachiyomi.ui.start

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.R

/** The top-level areas listed on the start screen. Each becomes a feature module. */
enum class StartSection(
    @param:StringRes val title: Int,
) {
    Library(R.string.start_section_library),
    Updates(R.string.start_section_updates),
    History(R.string.start_section_history),
    Browse(R.string.start_section_browse),
    More(R.string.start_section_more),
}
