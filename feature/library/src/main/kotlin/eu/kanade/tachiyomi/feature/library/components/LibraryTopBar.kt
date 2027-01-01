package eu.kanade.tachiyomi.feature.library.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.tachiBarSwap
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFadeThrough
import eu.kanade.tachiyomi.core.ui.components.IncognitoMark
import eu.kanade.tachiyomi.core.ui.components.SearchLeadingIcon
import eu.kanade.tachiyomi.core.ui.components.TachiBarSearchInput
import eu.kanade.tachiyomi.core.ui.components.TachiCollapsingTitle
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchCard
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardPlace
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

// J2K's search card: the 56 dp action bar less its 4 dp margins, a touch target tall.
private val SearchCardHeight = TachiTokens.TouchTarget

// J2K's action bar above the big title.
private val ToolbarRowHeight = 56.dp

// J2K lifts the search card with a 4dp shadow once it floats alone over the list.
private val FloatingCardElevation = 4.dp

internal const val LIBRARY_TOP_BAR_TAG = "library_top_bar"
internal const val LIBRARY_LARGE_TITLE_TAG = "library_large_title"

/**
 * The J2K library top bar. With [isLargeToolbar] a big title sits under J2K's tall toolbar space and
 * scrolls away while the floating search card stays, lifted by a shadow once it floats alone. As the
 * big title folds, J2K's small centered title fades in on the toolbar row above the card. Without
 * it, as J2K's search-only mode, the card is the whole bar and leaves on scroll down, back on scroll up.
 * The card shows the section on screen under its hint, and [actions] sit at its end, told whether the search is open.
 */
@Suppress("LongParameterList", "ContentSlotReused") // The bar's slots; the menu keeps nothing across toolbar sizes.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryTopBar(
    title: String,
    search: LibrarySearchBarState,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    isLargeToolbar: Boolean = true,
    selectionBar: (@Composable () -> Unit)? = null,
    /** The menu beside the big title, or at the end of the card where there is no title. */
    menu: @Composable () -> Unit = {},
    /** What stands under the search; it stays while works are picked, so the list keeps its place. */
    below: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.(isSearching: Boolean) -> Unit = {},
) {
    val isFloatingAlone by remember(scrollBehavior, isLargeToolbar) {
        derivedStateOf { isLargeToolbar && scrollBehavior.state.collapsedFraction >= 1f }
    }

    val cardElevation by animateDpAsState(
        targetValue = if (isFloatingAlone) FloatingCardElevation else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "libraryCardElevation",
    )

    val isSearchFocused by search.interactionSource.collectIsFocusedAsState()

    TitleFold(
        isFolded = isSearchFocused || search.field.text.isNotEmpty(),
        isLargeToolbar = isLargeToolbar,
        scrollBehavior = scrollBehavior,
    )

    val searchRow: @Composable () -> Unit = {
        SearchRow(
            search = search,
            selectionBar = selectionBar,
            elevation = cardElevation,
            actions = { isSearching ->
                actions(isSearching)

                if (!isLargeToolbar && !isSearching) menu()
            },
        )

        below?.invoke()
    }

    Column(modifier = modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets).testTag(LIBRARY_TOP_BAR_TAG)) {
        if (isLargeToolbar) {
            TachiCollapsingTitle(
                title = title,
                scrollBehavior = scrollBehavior,
                toolbarRowHeight = ToolbarRowHeight,
                modifier = Modifier.testTag(LIBRARY_LARGE_TITLE_TAG),
                actions = {
                    TitleMenu(isShown = selectionBar == null, menu = menu)
                },
            )

            searchRow()
        } else {
            // Picking entries keeps the bar on screen whatever the scroll did.
            LibraryScrollAwayBar(scrollBehavior = scrollBehavior, isPinned = selectionBar != null) {
                Column { searchRow() }
            }
        }
    }
}

// The menu leaves its height, which is the title's, so the list under it stays still.
@Composable
private fun TitleMenu(
    isShown: Boolean,
    menu: @Composable () -> Unit,
) {
    val fade = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Box(modifier = Modifier.height(LocalTachiSpacing.current.control)) {
        AnimatedVisibility(visible = isShown, enter = fadeIn(fade), exit = fadeOut(fade)) { menu() }
    }
}

// The selection takes over the search card while entries are picked.
@Composable
private fun SearchRow(
    search: LibrarySearchBarState,
    selectionBar: (@Composable () -> Unit)?,
    elevation: Dp,
    actions: @Composable RowScope.(isSearching: Boolean) -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        LibrarySearchCard(
            searchState = search,
            selectionBar = selectionBar,
            elevation = elevation,
            modifier = Modifier.widthIn(max = LibrarySurfaceMaxWidth).tachiSearchCardPlace(),
            actions = actions,
        )
    }
}

/**
 * What the search card needs: the text, an optional subtitle, the submit action, J2K's search hint
 * ([suggestion], filled in by a long press on the search icon) and the search it repeats.
 */
@Stable
internal data class LibrarySearchBarState(
    val field: TextFieldState,
    val subtitle: String?,
    val onSubmit: (String) -> Unit,
    val suggestion: String? = null,
    /** The last search, which a long press on the search icon repeats while there is no [suggestion]. */
    val lastQuery: String? = null,
    // Bumped to move the focus into the field.
    val focusRequest: Int = 0,
    val eraser: LibrarySearchTermEraser = LibrarySearchTermEraser(),
    val searchAll: LibrarySearchAllToggle? = null,
    /** Tells whether the search is open. */
    val interactionSource: MutableInteractionSource = MutableInteractionSource(),
)

// A request above zero moves the focus once.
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
    selectionBar: (@Composable () -> Unit)?,
    elevation: Dp,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.(isSearching: Boolean) -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val endTyping = rememberTypingEnd()
    val interactionSource = searchState.interactionSource
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isActive = isFocused || searchState.field.text.isNotEmpty()
    val focusRequester = remember { FocusRequester() }
    val close = { closeSearch(searchState.field, focusManager) }

    FocusOnRequest(request = searchState.focusRequest, focusRequester = focusRequester)

    BackHandler(enabled = isActive, onBack = close)

    val search = { query: String ->
        searchState.field.setTextAndPlaceCursorAtEnd(query)
        searchState.onSubmit(query)
        endTyping()
    }

    TachiSearchCard(modifier = modifier, elevation = elevation) {
        SelectionSwap(selectionBar = selectionBar) {
            Row(
                modifier = Modifier.heightIn(min = SearchCardHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchLeadingIcon(
                    isActive = isActive,
                    onClose = close,
                    onOpen = { focusRequester.requestFocus() },
                    onLongClick =
                        (searchState.suggestion?.removeSuffix("…") ?: searchState.lastQuery)
                            ?.let { query -> { search(query) } },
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
                        contentDescription = stringResource(UiR.string.ui_clear),
                        onClick = { searchState.field.clearText() },
                    )
                }

                IncognitoMark()
                actions(isActive)
            }
        }
    }
}

// The picks are gone while the bar fades out, so it leaves with the last ones.
@Composable
private fun SelectionSwap(
    selectionBar: (@Composable () -> Unit)?,
    search: @Composable () -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    var lastSelectionBar by remember { mutableStateOf(selectionBar) }

    if (selectionBar != null) lastSelectionBar = selectionBar

    AnimatedContent(
        targetState = selectionBar != null,
        transitionSpec = { tachiBarSwap(isReduced) },
        contentAlignment = Alignment.Center,
        label = "search or selection",
    ) { isSelecting ->
        if (isSelecting) lastSelectionBar?.invoke() else search()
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
    val isFocused by interactionSource.collectIsFocusedAsState()

    // While typing the hint is plain and the category line steps aside, so the cursor has the field alone.
    val hint =
        search.suggestion
            ?.takeIf { !isFocused }
            ?.let { suggestion -> stringResource(R.string.library_search_suggestion_hint, suggestion) }
            ?: stringResource(R.string.library_search_hint)

    TachiBarSearchInput(
        state = search.field,
        onSearch = onSubmit,
        modifier = modifier,
        inputTransformation = search.eraser,
        textStyle = MaterialTheme.typography.bodyLarge,
        interactionSource = interactionSource,
        hint = { SearchHint(hint = hint, subtitle = search.subtitle, isFocused = isFocused) },
    )
}

// The hint over an empty field and, until it is focused, the category line under it.
@Composable
internal fun SearchHint(
    hint: String,
    subtitle: String?,
    isFocused: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val isReduced = LocalReduceMotion.current
    val motion = MaterialTheme.motionScheme
    val fade = if (isReduced) snap() else motion.fastEffectsSpec<Float>()
    val grow = if (isReduced) snap() else motion.fastSpatialSpec<IntSize>()

    Column {
        // One hint leaves before the next one comes: drawn over each other they cannot be read.
        val swap = tachiFadeThrough(isReduced)

        AnimatedContent(targetState = hint, transitionSpec = { swap }, label = "search hint") { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        AnimatedVisibility(
            visible = !isFocused && subtitle != null,
            enter = fadeIn(fade) + expandVertically(grow),
            exit = fadeOut(fade) + shrinkVertically(grow),
        ) {
            Text(
                text = subtitle.orEmpty(),
                // J2K's search toolbar subtitle is textAppearanceBodySmall.
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// The big title and the toolbar row fold while searching, and come back at the top. Picking leaves them alone, so the
// work under the finger keeps its place.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TitleFold(
    isFolded: Boolean,
    isLargeToolbar: Boolean,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val foldSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(key1 = isFolded, key2 = isLargeToolbar) {
        val state = scrollBehavior.state
        val target = titleFoldTarget(isFolded = isFolded, isLargeToolbar = isLargeToolbar, state = state)

        // Opening again it jumps: on the way the folded bar's small centered title would flash before the large one.
        if (target != null && !isFolded) state.heightOffset = target

        if (target != null && isFolded) {
            animate(initialValue = state.heightOffset, targetValue = target, animationSpec = foldSpec) { value, _ ->
                state.heightOffset = value
            }
        }
    }
}

// Where the bar folds to: closed while searching, open again at the top, and left alone when scrolled.
@OptIn(ExperimentalMaterial3Api::class)
private fun titleFoldTarget(
    isFolded: Boolean,
    isLargeToolbar: Boolean,
    state: TopAppBarState,
): Float? =
    when {
        !isLargeToolbar -> null
        isFolded -> state.heightOffsetLimit
        state.contentOffset >= 0f -> 0f
        else -> null
    }
