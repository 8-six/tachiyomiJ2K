package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.CategoryDetails

/** One user category on the Edit categories screen. */
@Immutable
data class CategoryRow(
    val id: Long,
    val name: String,
    val details: CategoryDetails = CategoryDetails(),
)
