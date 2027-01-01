package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.core.ui.components.TachiCategorySheet
import eu.kanade.tachiyomi.core.ui.components.checkedNames
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryPick

/** The categories a new library work goes to, when the default category is "always ask". */
@Composable
internal fun SourceCategorySheet(
    pick: SourceCategoryPick,
    onPick: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val picks = remember(pick) { pick.names.map { name -> CategoryPick(name) } }

    TachiCategorySheet(
        picks = picks,
        onConfirm = { states -> onPick(states.checkedNames()) },
        onDismiss = onDismiss,
    )
}
