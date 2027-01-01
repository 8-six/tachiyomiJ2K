package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Shows [notice] in [host] and tells how it ended. */
@Composable
internal fun CategoriesNoticeEffect(
    notice: CategoriesNotice,
    host: SnackbarHostState,
    onEvent: (CategoriesEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(notice.id) {
        val result =
            when (notice) {
                is CategoriesNotice.Deleted -> {
                    host.showSnackbar(
                        message =
                            resources.getQuantityString(
                                R.plurals.library_categories_deleted,
                                notice.count,
                                notice.count,
                            ),
                        actionLabel = resources.getString(UiR.string.ui_undo),
                        duration = SnackbarDuration.Long,
                    )
                }

                is CategoriesNotice.NameTaken -> {
                    host.showSnackbar(message = resources.getString(R.string.library_category_exists))
                }
            }

        currentOnEvent(
            if (notice is CategoriesNotice.Deleted && result == SnackbarResult.ActionPerformed) {
                CategoriesEvent.DeleteUndone(notice.id)
            } else {
                CategoriesEvent.NoticeDismissed(notice.id)
            },
        )
    }
}
