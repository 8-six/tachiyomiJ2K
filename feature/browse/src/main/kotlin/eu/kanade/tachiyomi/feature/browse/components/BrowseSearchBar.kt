package eu.kanade.tachiyomi.feature.browse.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.feature.browse.R

const val BROWSE_SEARCH_TAG = "browse_search"
const val BROWSE_GLOBAL_SEARCH_TAG = "browse_global_search"

/**
 * J2K's floating search pill over the sources. Typing lists the sources that match; the keyboard's search key or the
 * arrow looks for the text among the works of every source. Back leaves the search.
 */
@Composable
internal fun BrowseSearchBar(
    field: TextFieldState,
    modifier: Modifier = Modifier,
    onGlobalSearch: ((String) -> Unit)? = null,
) {
    val endTyping = rememberTypingEnd()
    val search =
        onGlobalSearch?.let { open ->
            {
                val query = field.text.toString().trim()

                endTyping()

                if (query.isNotEmpty()) open(query)
            }
        }

    BackHandler(enabled = field.text.isNotEmpty(), onBack = field::clearText)
    TachiSearchBar(
        field = field,
        hint = stringResource(R.string.browse_search),
        clearLabel = stringResource(R.string.browse_search_clear),
        onSearch = search ?: endTyping,
        modifier = modifier,
        fieldModifier = Modifier.testTag(BROWSE_SEARCH_TAG),
        typedActions = {
            if (search != null) {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.global_search_title),
                    onClick = search,
                    modifier = Modifier.testTag(BROWSE_GLOBAL_SEARCH_TAG),
                )
            }
        },
    )
}
