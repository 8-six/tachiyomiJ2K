package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.IncognitoMark
import eu.kanade.tachiyomi.core.ui.components.TachiCollapsingTitle
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardColor
import eu.kanade.tachiyomi.feature.browse.R

const val BROWSE_SEARCH_TAG = "browse_search"
const val BROWSE_GLOBAL_SEARCH_TAG = "browse_global_search"

private val SearchCardShape = RoundedCornerShape(24.dp)
private val SearchIconPadding = 12.dp

/**
 * The J2K Browse top bar: the big tab title that scrolls away and the floating search pill. Typing filters the
 * sources; the keyboard's search key or the arrow runs J2K's global search with the text.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowseTopBar(
    field: TextFieldState,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    onGlobalSearch: ((String) -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
        TachiCollapsingTitle(title = stringResource(R.string.browse_title), scrollBehavior = scrollBehavior)
        BrowseSearchCard(
            field = field,
            onGlobalSearch = onGlobalSearch,
            actions = actions,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun BrowseSearchCard(
    field: TextFieldState,
    onGlobalSearch: ((String) -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val search =
        onGlobalSearch?.let { open ->
            {
                val query = field.text.toString().trim()

                focusManager.clearFocus()

                if (query.isNotEmpty()) open(query)
            }
        }

    Surface(
        modifier = modifier.heightIn(min = TachiTokens.TouchTarget),
        shape = SearchCardShape,
        color = tachiSearchCardColor(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = SearchIconPadding).size(TachiTokens.Icon),
            )
            BrowseSearchInput(
                field = field,
                onSearch = search ?: { focusManager.clearFocus() },
                modifier = Modifier.weight(1f),
            )

            if (field.text.isNotEmpty()) {
                TachiIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.browse_search_clear),
                    onClick = { field.clearText() },
                )

                if (search != null) {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.global_search_title),
                        onClick = search,
                        modifier = Modifier.testTag(BROWSE_GLOBAL_SEARCH_TAG),
                    )
                }
            }

            IncognitoMark()
            actions()
        }
    }
}

@Composable
private fun BrowseSearchInput(
    field: TextFieldState,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        state = field,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearch() },
        modifier = modifier.testTag(BROWSE_SEARCH_TAG),
        decorator = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (field.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.browse_search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                innerTextField()
            }
        },
    )
}
