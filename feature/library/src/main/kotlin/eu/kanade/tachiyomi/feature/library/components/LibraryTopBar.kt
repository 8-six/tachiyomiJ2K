package eu.kanade.tachiyomi.feature.library.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFadeThrough
import eu.kanade.tachiyomi.core.ui.components.IncognitoMark
import eu.kanade.tachiyomi.core.ui.components.TachiCollapsingTitle
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardColor
import eu.kanade.tachiyomi.feature.library.R

// J2K's search card: the 56 dp action bar less its 4 dp margins.
private val SearchCardHeight = 48.dp
private val SearchCardShape = RoundedCornerShape(24.dp)
private val SubtitleSize = 12.sp

private val ToolbarRowHeight = 48.dp

// J2K lifts the search card with a 4dp shadow once it floats alone over the list.
private val FloatingCardElevation = 4.dp

internal const val LIBRARY_TOP_BAR_TAG = "library_top_bar"
internal const val LIBRARY_LARGE_TITLE_TAG = "library_large_title"

/**
 * The J2K library top bar. With [isLargeToolbar] a big title sits under J2K's tall toolbar space and
 * scrolls away while the floating search card stays, lifted by a shadow once it floats alone. As the
 * big title folds, J2K's small centered title fades in on the toolbar row above the card. Without
 * it, as J2K's search-only mode, the card is the whole bar and leaves on scroll down, back on scroll up.
 * The card shows the section on screen under its hint, and [actions] sit at its end.
 */
@Suppress("LongParameterList") // Title, search, scroll, toolbar size, the selection bar and actions are separate slots.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryTopBar(
    title: String,
    search: LibrarySearchBarState,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    isLargeToolbar: Boolean = true,
    selectionBar: (@Composable (Modifier) -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val isFloatingAlone by remember(scrollBehavior, isLargeToolbar) {
        derivedStateOf { isLargeToolbar && scrollBehavior.state.collapsedFraction >= 1f }
    }

    val cardElevation by animateDpAsState(
        targetValue = if (isFloatingAlone) FloatingCardElevation else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "libraryCardElevation",
    )
    // J2K keeps the actions on the toolbar row above the big title; they join the card once it floats alone.
    val isActionsInCard = !isLargeToolbar || isFloatingAlone
    var isSearchActive by remember { mutableStateOf(false) }

    SearchFold(
        isActive = isSearchActive || selectionBar != null,
        isLargeToolbar = isLargeToolbar,
        scrollBehavior = scrollBehavior,
    )

    val searchRow = @Composable {
        SearchRow(
            search = search,
            onActiveChange = { isActive -> isSearchActive = isActive },
            selectionBar = selectionBar,
            elevation = cardElevation,
            actions = if (isActionsInCard) actions else NoActions,
        )
    }

    Column(modifier = modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets).testTag(LIBRARY_TOP_BAR_TAG)) {
        when {
            isLargeToolbar -> {
                LargeTitle(
                    title = title,
                    scrollBehavior = scrollBehavior,
                    actions = actions.takeIf { selectionBar == null && !isFloatingAlone },
                )

                searchRow()
            }

            // Picking entries keeps the selection bar on screen whatever the scroll did.
            selectionBar != null -> {
                searchRow()
            }

            else -> {
                LibraryScrollAwayBar(scrollBehavior = scrollBehavior) { searchRow() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchRow(
    search: LibrarySearchBarState,
    onActiveChange: (Boolean) -> Unit,
    selectionBar: (@Composable (Modifier) -> Unit)?,
    elevation: Dp,
    actions: @Composable RowScope.() -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Row(
            modifier =
                Modifier
                    .widthIn(max = LibrarySurfaceMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // J2K's selection mode takes the search card's place while entries are picked.
            val isReduced = LocalReduceMotion.current

            AnimatedContent(
                targetState = selectionBar != null,
                modifier = Modifier.weight(1f),
                transitionSpec = { tachiFadeThrough(isReduced) },
                label = "search or selection",
            ) { isSelecting ->
                if (isSelecting && selectionBar != null) {
                    selectionBar(Modifier.fillMaxWidth())
                } else {
                    LibrarySearchCard(
                        searchState = search,
                        onActiveChange = onActiveChange,
                        elevation = elevation,
                        modifier = Modifier.fillMaxWidth(),
                        actions = actions,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LargeTitle(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    actions: (@Composable RowScope.() -> Unit)?,
) {
    val rowPx = with(LocalDensity.current) { ToolbarRowHeight.roundToPx() }

    // The actions must not size this layout: a 56 dp row kept the search card low while the title folded.
    Layout(
        content = {
            TachiCollapsingTitle(
                title = title,
                scrollBehavior = scrollBehavior,
                toolbarRowHeight = ToolbarRowHeight,
                modifier = Modifier.testTag(LIBRARY_LARGE_TITLE_TAG),
            )

            if (actions != null) {
                Row(
                    modifier = Modifier.height(ToolbarRowHeight).padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        },
        modifier = Modifier.clipToBounds(),
    ) { measurables, constraints ->
        val titlePlaceable = measurables[0].measure(constraints)
        val actionsPlaceable =
            measurables.getOrNull(1)?.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = rowPx))

        layout(width = titlePlaceable.width, height = titlePlaceable.height) {
            titlePlaceable.place(0, 0)
            actionsPlaceable?.placeRelativeWithLayer(
                x = titlePlaceable.width - actionsPlaceable.width,
                y = (titlePlaceable.height - rowPx).coerceAtMost(0),
            ) {
                alpha = (titlePlaceable.height.toFloat() / rowPx).coerceIn(minimumValue = 0f, maximumValue = 1f)
            }
        }
    }
}

private val NoActions: @Composable RowScope.() -> Unit = {}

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
    // Bumped to move the focus into the field, as the category selector's long press does.
    val focusRequest: Int = 0,
    /** Opens J2K's search builder, whose button shows while the search is open. */
    val onBuilderClick: (() -> Unit)? = null,
    val eraser: LibrarySearchTermEraser = LibrarySearchTermEraser(),
    val searchAll: LibrarySearchAllToggle? = null,
)

// A request above zero moves the focus once, as the category selector's long press asks for.
@Suppress("UnnecessaryLaunchedEffect") // requestFocus needs the field in the tree, so it waits a frame.
@Composable
private fun FocusOnRequest(
    request: Int,
    focusRequester: FocusRequester,
) {
    LaunchedEffect(request) {
        if (request > 0) focusRequester.requestFocus()
    }
}

private fun closeSearch(
    field: TextFieldState,
    focusManager: FocusManager,
) {
    field.clearText()
    focusManager.clearFocus()
}

@Composable
private fun LibrarySearchCard(
    searchState: LibrarySearchBarState,
    onActiveChange: (Boolean) -> Unit,
    elevation: Dp,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isActive = isFocused || searchState.field.text.isNotEmpty()

    SideEffect { onActiveChange(isActive) }
    val focusRequester = remember { FocusRequester() }
    val close = { closeSearch(searchState.field, focusManager) }

    FocusOnRequest(request = searchState.focusRequest, focusRequester = focusRequester)

    BackHandler(enabled = isActive, onBack = close)

    val search = { query: String ->
        searchState.field.setTextAndPlaceCursorAtEnd(query)
        searchState.onSubmit(query)
        focusManager.clearFocus()
    }

    Surface(
        modifier = modifier.heightIn(min = SearchCardHeight),
        shape = SearchCardShape,
        color = tachiSearchCardColor(),
        shadowElevation = elevation,
    ) {
        Column {
            Row(
                modifier = Modifier.heightIn(min = SearchCardHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchLeadingIcon(
                    isActive = isActive,
                    onClose = close,
                    onOpen = { focusRequester.requestFocus() },
                    onLongClick = searchState.suggestion?.let { hint -> { search(hint.removeSuffix("…")) } },
                )

                SearchField(
                    search = searchState,
                    interactionSource = interactionSource,
                    onSubmit = { search(searchState.field.text.toString()) },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                )

                searchState.searchAll?.let { toggle -> SearchAllButton(toggle = toggle) }

                if (searchState.field.text.isNotEmpty()) {
                    TachiIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.library_search_clear),
                        onClick = { searchState.field.clearText() },
                    )
                }

                IncognitoMark()
                SearchCardActions(
                    onBuilderClick = searchState.onBuilderClick.takeIf { isActive },
                    actions = actions,
                )
            }

            LibrarySearchHistory(
                searchState = searchState,
                isVisible = isFocused && searchState.field.text.isEmpty(),
                onSearch = search,
            )
        }
    }
}

// As in J2K, an open search hides the library's own actions and offers its builder instead.
@Composable
private fun RowScope.SearchCardActions(
    onBuilderClick: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
) {
    if (onBuilderClick != null) {
        TachiIconButton(
            icon = ImageVector.vectorResource(R.drawable.ic_tune_24dp),
            contentDescription = stringResource(R.string.library_search_builder),
            onClick = onBuilderClick,
        )
    } else {
        actions()
    }
}

// The J2K search action: a tap opens the search and a long press searches the current hint.
@Composable
private fun SearchField(
    search: LibrarySearchBarState,
    interactionSource: MutableInteractionSource,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isFocused by interactionSource.collectIsFocusedAsState()

    // While typing the hint is plain and the category line steps aside, so the cursor has the field alone.
    val hint =
        search.suggestion
            ?.takeIf { !isFocused }
            ?.let { suggestion -> stringResource(R.string.library_search_suggestion_hint, suggestion) }
            ?: stringResource(R.string.library_search_hint)

    BasicTextField(
        state = search.field,
        modifier = modifier,
        inputTransformation = search.eraser,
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
                        Crossfade(
                            targetState = hint,
                            animationSpec = tween(durationMillis = SEARCH_TEXT_MILLIS),
                            label = "search hint",
                        ) { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        AnimatedVisibility(
                            visible = !isFocused && search.subtitle != null,
                            enter = fadeIn(tween(SEARCH_TEXT_MILLIS)) + expandVertically(tween(SEARCH_TEXT_MILLIS)),
                            exit = fadeOut(tween(SEARCH_TEXT_MILLIS)) + shrinkVertically(tween(SEARCH_TEXT_MILLIS)),
                        ) {
                            Text(
                                text = search.subtitle.orEmpty(),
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

// J2K folds the big title and the toolbar row while the search is active, and brings them back at the top.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchFold(
    isActive: Boolean,
    isLargeToolbar: Boolean,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val foldSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(key1 = isActive, key2 = isLargeToolbar) {
        val state = scrollBehavior.state
        val target = searchFoldTarget(isActive = isActive, isLargeToolbar = isLargeToolbar, state = state)

        if (target != null) {
            animate(initialValue = state.heightOffset, targetValue = target, animationSpec = foldSpec) { value, _ ->
                state.heightOffset = value
            }
        }
    }
}

// Where the bar folds to: closed while searching, open again at the top, and left alone when scrolled.
@OptIn(ExperimentalMaterial3Api::class)
private fun searchFoldTarget(
    isActive: Boolean,
    isLargeToolbar: Boolean,
    state: TopAppBarState,
): Float? =
    when {
        !isLargeToolbar -> null
        isActive -> state.heightOffsetLimit
        state.contentOffset >= 0f -> 0f
        else -> null
    }

internal const val SEARCH_TEXT_MILLIS = 150
