package eu.kanade.tachiyomi.feature.library.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.library.R
import kotlin.math.roundToInt

private val SearchCardHeight = 48.dp
private val SearchCardShape = RoundedCornerShape(24.dp)
private val SubtitleSize = 12.sp

/**
 * The J2K library top bar: a big title that scrolls away with the grid and the floating search
 * card that stays. The card shows the section on screen under its hint, and [actions] sit at its
 * end.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryTopBar(
    title: String,
    search: LibrarySearchBarState,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
        CollapsingTitle(title = title, scrollBehavior = scrollBehavior)

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LibrarySearchCard(searchState = search, modifier = Modifier.weight(1f), actions = actions)
        }
    }
}

/**
 * What the search card needs: the text, an optional subtitle, the submit action, J2K's search hint
 * ([suggestion], filled in by a long press on the search icon) and this session's recent searches.
 */
@Stable
internal data class LibrarySearchBarState(
    val field: TextFieldState,
    val subtitle: String?,
    val onSubmit: (String) -> Unit,
    val suggestion: String? = null,
    val history: List<String> = emptyList(),
    val onHistoryClear: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollapsingTitle(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val state = scrollBehavior.state

    Layout(
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 24.dp, bottom = 12.dp),
            )
        },
        modifier = Modifier.clipToBounds(),
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val limit = -placeable.height.toFloat()

        if (state.heightOffsetLimit != limit) state.heightOffsetLimit = limit

        // Reading the offset here keeps scrolling to a relayout, with no recomposition.
        val height =
            (placeable.height + state.heightOffset)
                .roundToInt()
                .coerceIn(minimumValue = 0, maximumValue = placeable.height)

        layout(constraints.maxWidth, height) { placeable.place(x = 0, y = height - placeable.height) }
    }
}

@Composable
private fun LibrarySearchCard(
    searchState: LibrarySearchBarState,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isActive = isFocused || searchState.field.text.isNotEmpty()
    val focusRequester = remember { FocusRequester() }
    val close = {
        searchState.field.clearText()
        focusManager.clearFocus()
    }

    BackHandler(enabled = isActive, onBack = close)

    val search = { query: String ->
        searchState.field.setTextAndPlaceCursorAtEnd(query)
        searchState.onSubmit(query)
        focusManager.clearFocus()
    }

    Surface(
        modifier = modifier.heightIn(min = SearchCardHeight),
        shape = SearchCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isActive) {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.library_search_close),
                        onClick = close,
                    )
                } else {
                    SearchIconButton(
                        onClick = { focusRequester.requestFocus() },
                        onLongClick = searchState.suggestion?.let { hint -> { search(hint.removeSuffix("…")) } },
                    )
                }

                SearchField(
                    search = searchState,
                    interactionSource = interactionSource,
                    onSubmit = { search(searchState.field.text.toString()) },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                )

                if (searchState.field.text.isNotEmpty()) {
                    TachiIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.library_search_clear),
                        onClick = { searchState.field.clearText() },
                    )
                }

                actions()
            }

            LibrarySearchHistory(
                searchState = searchState,
                isVisible = isFocused && searchState.field.text.isEmpty(),
                onSearch = search,
            )
        }
    }
}

// The J2K search action: a tap opens the search and a long press searches the current hint.
@Composable
private fun SearchIconButton(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    Box(
        modifier =
            Modifier
                .size(TachiTokens.TouchTarget)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.library_search),
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = stringResource(R.string.library_search),
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}

@Composable
private fun SearchField(
    search: LibrarySearchBarState,
    interactionSource: MutableInteractionSource,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val hint =
        search.suggestion?.let { suggestion -> stringResource(R.string.library_search_suggestion_hint, suggestion) }
            ?: stringResource(R.string.library_search_hint)

    BasicTextField(
        state = search.field,
        modifier = modifier,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSubmit() },
        interactionSource = interactionSource,
        cursorBrush = SolidColor(colors.primary),
        decorator = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (search.field.text.isEmpty()) {
                    Column {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        search.subtitle?.let { subtitle ->
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = SubtitleSize),
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                innerTextField()
            }
        },
    )
}
