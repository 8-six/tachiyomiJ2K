package eu.kanade.tachiyomi.data.database.models

import android.content.Context
import androidx.annotation.StringRes
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.library.LibrarySort
import java.io.Serializable

interface Category : Serializable {
    var id: Int?

    var name: String

    var order: Int

    var flags: Int

    var mangaOrder: List<Long>

    var mangaSort: Char?

    var isAlone: Boolean

    var isHidden: Boolean

    var isDynamic: Boolean

    var sourceId: Long?

    var langId: String?

    // 8SIX -->

    /** [ContentType] of the library tab this category belongs to. */
    var contentType: Int
    // 8SIX <--

    // KMK -->

    /** Id of the parent category, or 0 for a top-level category. */
    var parentId: Int

    /** Name of the parent category (read-only, filled by the database query). */
    var parentName: String?

    /** Normalized tracker status (see SmartCategorySync) this category is bound to, 0 for none. */
    var trackerStatus: Int

    /** Hours between automatic updates of this category, 0 to follow the global schedule. */
    var updateInterval: Int

    /** Epoch millis of the last scheduled update that included this category. */
    var updateLastRun: Long

    // 8SIX -->

    /** When the category was created, 0 if before this was recorded. */
    var dateAdded: Long

    /** When the category was last renamed or had its settings changed, 0 if never recorded. */
    var dateModified: Long
    // 8SIX <--

    val displayName: String
        get() = parentName?.let { "$it › $name" } ?: name
    // KMK <--

    fun isAscending(): Boolean = ((mangaSort?.minus('a') ?: 0) % 2) != 1

    fun sortingMode(nullAsDND: Boolean = false): LibrarySort? =
        LibrarySort.valueOf(mangaSort)
            ?: if (nullAsDND && !isDynamic) LibrarySort.DragAndDrop else null

    val isDragAndDrop
        get() =
            (
                mangaSort == null ||
                    mangaSort == LibrarySort.DragAndDrop.categoryValue
            ) &&
                !isDynamic

    @StringRes
    fun sortRes(): Int = (LibrarySort.valueOf(mangaSort) ?: LibrarySort.DragAndDrop).stringRes(isDynamic)

    fun changeSortTo(sort: Int) {
        mangaSort = (LibrarySort.valueOf(sort) ?: LibrarySort.Title).categoryValue
    }

    companion object {
        var lastCategoriesAddedTo = emptySet<Int>()

        fun create(name: String): Category =
            CategoryImpl().apply {
                this.name = name
                // 8SIX -->
                dateAdded = System.currentTimeMillis()
                dateModified = dateAdded
                // 8SIX <--
            }

        fun createDefault(context: Context): Category =
            create(context.getString(R.string.default_value)).apply {
                id = 0
            }

        fun createCustom(
            name: String,
            libSort: Int,
            ascending: Boolean,
        ): Category =
            create(name).apply {
                val librarySort = LibrarySort.valueOf(libSort) ?: LibrarySort.DragAndDrop
                changeSortTo(librarySort.mainValue)
                if (mangaSort != LibrarySort.DragAndDrop.categoryValue && !ascending) {
                    mangaSort = mangaSort?.plus(1)
                }
                isDynamic = true
            }

        fun createAll(
            context: Context,
            libSort: Int,
            ascending: Boolean,
        ): Category =
            createCustom(context.getString(R.string.all), libSort, ascending).apply {
                id = -1
                order = -1
                isAlone = true
            }
    }
}
