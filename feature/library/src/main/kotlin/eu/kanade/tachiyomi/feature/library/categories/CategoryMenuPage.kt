package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.feature.library.R

/** What the menu of a category lets choose, one page each. */
internal enum class CategoryMenuPage(
    val label: Int,
    val icon: Int,
) {
    FORMAT(R.string.library_format, R.drawable.ic_grid_view_24dp),
    SCHEDULE(R.string.library_category_interval, R.drawable.ic_refresh_24dp),
    DOWNLOADS(R.string.library_downloads, R.drawable.ic_file_download_24dp),
    GLOBAL_UPDATE(R.string.library_global_update, R.drawable.ic_library_books_24dp),
    STATUS(R.string.library_category_status, R.drawable.ic_progress_clock_24dp),
    PARENT(R.string.library_category_parent, R.drawable.ic_label_outline_24dp),
}

// A rule that already covers every category has nothing to ask of one.
internal fun CategoryMenuPage.isOffered(settings: CategorySettings): Boolean =
    when (this) {
        CategoryMenuPage.DOWNLOADS -> settings.flags.download != null
        CategoryMenuPage.GLOBAL_UPDATE -> settings.flags.update != null
        CategoryMenuPage.PARENT -> settings.parents.isNotEmpty()
        CategoryMenuPage.FORMAT, CategoryMenuPage.SCHEDULE, CategoryMenuPage.STATUS -> true
    }
