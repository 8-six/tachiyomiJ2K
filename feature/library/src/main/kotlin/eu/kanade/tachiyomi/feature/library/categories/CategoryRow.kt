package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.CategoryDetails

/** One user category on the Edit categories screen. */
@Immutable
data class CategoryRow(
    val id: Long,
    val name: String,
    val details: CategoryDetails = CategoryDetails(),
    /** How many parents up it sits, which J2K shows as an indent. */
    val depth: Int = 0,
    val mangaCount: Int = 0,
    val novelCount: Int = 0,
    /** Its rows in the database, one for each kind of work it can hold. */
    val ids: Set<Long> = setOf(id),
)
