package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.WorkBulkEdit
import eu.kanade.tachiyomi.core.data.WorkBulkEditState
import eu.kanade.tachiyomi.domain.library.SeriesType

/**
 * J2K's "Edit N series" while it is open. The picks start at what every work shares; [tags] are the chips shown,
 * and [addedTags] and [removedTags] are what Save applies to each work over its own tags.
 */
@Immutable
data class LibraryBulkEditForm(
    val count: Int,
    val initialStatus: Int? = null,
    val initialSeriesType: SeriesType? = null,
    val sharedTags: List<LibraryBulkTag> = emptyList(),
    val sourceTags: List<LibraryBulkTag> = emptyList(),
    val status: LibraryBulkPick<Int> = initialPick(initialStatus),
    val seriesType: LibraryBulkPick<SeriesType> = initialPick(initialSeriesType),
    val tags: List<LibraryBulkTag> = sharedTags,
    val addedTags: List<String> = emptyList(),
    val removedTags: List<String> = emptyList(),
    val areTagsReset: Boolean = false,
) {
    /** J2K warns that a new series type resets the reading mode of every picked work. */
    val isReadingModeReset: Boolean
        get() = seriesType != initialPick(initialSeriesType)
}

/** The dialog for [count] picked works that share what [state] holds. */
fun libraryBulkEditForm(
    count: Int,
    state: WorkBulkEditState,
): LibraryBulkEditForm =
    LibraryBulkEditForm(
        count = count,
        initialStatus = state.commonStatus,
        initialSeriesType = state.commonSeriesType,
        sharedTags = state.sharedTags.map { tag -> LibraryBulkTag(name = tag.name, isCustom = tag.isCustom) },
        sourceTags = state.sourceSharedTags.map { tag -> LibraryBulkTag(name = tag.name) },
    )

/** Adds each comma-separated tag of [text]; a removed shared tag comes back as it was. */
fun LibraryBulkEditForm.withTagsAdded(text: String): LibraryBulkEditForm =
    text
        .split(',')
        .map(String::trim)
        .filter(String::isNotEmpty)
        .fold(this) { form, tag -> form.withTag(tag) }

fun LibraryBulkEditForm.withoutTag(name: String): LibraryBulkEditForm {
    val isNew = addedTags.any { tag -> tag.sameTag(name) }
    val isTracked = isNew || removedTags.any { tag -> tag.sameTag(name) }

    return copy(
        tags = tags.filterNot { tag -> tag.name.sameTag(name) },
        addedTags = addedTags.filterNot { tag -> tag.sameTag(name) },
        removedTags = if (isTracked) removedTags else removedTags + name,
    )
}

/** J2K's "Reset tags": every work goes back to its source tags, shown as the ones they share. */
fun LibraryBulkEditForm.withTagsReset(): LibraryBulkEditForm =
    copy(tags = sourceTags, addedTags = emptyList(), removedTags = emptyList(), areTagsReset = true)

/** What Save writes; a pick left at the shared value changes nothing, as in J2K. */
fun LibraryBulkEditForm.toEdit(): WorkBulkEdit =
    WorkBulkEdit(
        status = status.valueOrNull().takeIf { status != initialPick(initialStatus) },
        isStatusReset = status == LibraryBulkPick.Source,
        seriesType = seriesType.valueOrNull().takeIf { isReadingModeReset },
        isSeriesTypeReset = seriesType == LibraryBulkPick.Source,
        areTagsReset = areTagsReset,
        addedTags = addedTags,
        removedTags = removedTags,
    )

private fun LibraryBulkEditForm.withTag(name: String): LibraryBulkEditForm {
    val original = (if (areTagsReset) sourceTags else sharedTags).find { tag -> tag.name.sameTag(name) }

    return when {
        tags.any { tag -> tag.name.sameTag(name) } -> {
            this
        }

        original != null -> {
            copy(tags = tags + original, removedTags = removedTags.filterNot { tag -> tag.sameTag(name) })
        }

        else -> {
            copy(tags = tags + LibraryBulkTag(name = name, isCustom = true), addedTags = addedTags + name)
        }
    }
}

private fun <T> LibraryBulkPick<T>.valueOrNull(): T? = (this as? LibraryBulkPick.Value)?.value

private fun String.sameTag(other: String): Boolean = equals(other, ignoreCase = true)
