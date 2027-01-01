package eu.kanade.tachiyomi.feature.browse.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceLayout

/** The layouts a source's menu offers, in the library's order, after the one that follows the library. */
internal enum class SourceLayoutOption(
    val layout: SourceLayout?,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    LIBRARY(layout = null, label = R.string.source_layout_library, icon = R.drawable.ic_library_outline_24dp),
    COMFORTABLE(
        layout = SourceLayout.COMFORTABLE,
        label = R.string.source_layout_comfortable,
        icon = R.drawable.ic_covers_titled_24dp,
    ),
    COMPACT(
        layout = SourceLayout.COMPACT,
        label = R.string.source_layout_compact,
        icon = R.drawable.ic_covers_compact_24dp,
    ),
    LIST(layout = SourceLayout.LIST, label = R.string.source_layout_list, icon = R.drawable.ic_view_list_24dp),
}
