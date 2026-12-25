package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.core.ui.components.TachiTabRow
import eu.kanade.tachiyomi.feature.browse.R
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

const val BROWSE_SHEET_TAG = "browse_sheet"

/** The tag of a tab of the Browse sheet. */
fun browseSheetTabTag(page: BrowseSheetPage): String = "browse_sheet_tab_${page.name.lowercase()}"

/** The pages of J2K's Browse sheet. The app draws them: their screens belong to other features. */
enum class BrowseSheetPage(
    internal val title: Int,
) {
    EXTENSIONS(R.string.browse_extensions),
    REPOSITORIES(R.string.browse_repositories),
    MIGRATION(R.string.browse_migration),
}

private val HandlePadding = 8.dp
private val TabLabelMinSize = 10.sp
private const val TAB_LABEL_STEP = 0.25f

// The space Material leaves on each side of a tab's text.
private val TabLabelPadding = 16.dp
private const val SHEET_HEIGHT_FRACTION = 0.92f

/** What shows of the sheet while it rests at the bottom: the drag handle and the tabs. */
internal val BrowseSheetPeekHeight = 68.dp

/**
 * J2K's Browse sheet: it peeks at the bottom with its tabs, and a drag or a tap on a tab opens it. A page is only
 * composed once the sheet was pulled up, so the repositories are not read before anyone looks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowseSheet(
    sheetState: SheetState,
    page: @Composable (BrowseSheetPage) -> Unit,
    modifier: Modifier = Modifier,
    request: BrowseSheetAction? = null,
    onRequestHandle: () -> Unit = {},
) {
    val pages = BrowseSheetPage.entries
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    var isOpened by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(sheetState) {
        var resting: Float? = null

        // The offset throws until the sheet is laid out; it shrinks as soon as a drag starts.
        snapshotFlow { sheetState.offsetOrNull() }
            .filterNotNull()
            .collect { offset ->
                val start = resting ?: offset.also { resting = it }

                if (offset < start) isOpened = true
            }
    }

    SheetRequestEffect(request = request, onHandle = onRequestHandle) { action ->
        if (action == BrowseSheetAction.TOGGLE && sheetState.targetValue == SheetValue.Expanded) {
            sheetState.partialExpand()
        } else {
            isOpened = true
            pager.scrollToPage(BrowseSheetPage.EXTENSIONS.ordinal)
            sheetState.expand()
        }
    }

    Column(modifier = modifier.fillMaxWidth().fillMaxHeight(SHEET_HEIGHT_FRACTION).testTag(BROWSE_SHEET_TAG)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = HandlePadding),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(width = 32.dp, height = 4.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
            )
        }

        BrowseSheetTabs(current = pager.currentPage) { index ->
            isOpened = true
            scope.launch { sheetState.expand() }
            scope.launch { pager.animateScrollToPage(index) }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (isOpened || sheetState.currentValue == SheetValue.Expanded) page(pages[index])
            }
        }
    }
}

@Composable
private fun BrowseSheetTabs(
    current: Int,
    onSelect: (Int) -> Unit,
) {
    val pages = BrowseSheetPage.entries

    BoxWithConstraints {
        val labelSize = commonLabelSize(tabWidth = maxWidth / pages.size)

        TachiTabRow(
            selectedTabIndex = current,
            containerColor = Color.Transparent,
            modifier = Modifier.shakyTaps(tabs = pages.size, onTap = onSelect),
        ) {
            pages.forEachIndexed { index, entry ->
                TachiTab(
                    selected = index == current,
                    onClick = { onSelect(index) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(browseSheetTabTag(entry)),
                    text = {
                        Text(
                            text = stringResource(entry.title),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = labelSize,
                        )
                    },
                )
            }
        }
    }
}

// The tabs share the width: with a large font a long name shrinks instead of losing its end, and the others with it.
@Composable
private fun commonLabelSize(tabWidth: Dp): TextUnit {
    val titles = BrowseSheetPage.entries.map { entry -> stringResource(entry.title) }
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleSmall
    val room = with(LocalDensity.current) { (tabWidth - TabLabelPadding * 2).toPx() }

    return remember(measurer, titles, style, room) {
        val fitting =
            generateSequence(style.fontSize.value) { size -> size - TAB_LABEL_STEP }
                .takeWhile { size -> size > TabLabelMinSize.value }
                .map { size -> size.sp }
                .firstOrNull { size ->
                    val sized = style.copy(fontSize = size)

                    titles.all { title ->
                        measurer.measure(text = title, style = sized, maxLines = 1).size.width <= room
                    }
                }

        fitting ?: TabLabelMinSize
    }
}

// The navigation bar, a notification or a link asks. Each request is answered at once, so the next one is seen even
// while the sheet still moves.
@Composable
private fun SheetRequestEffect(
    request: BrowseSheetAction?,
    onHandle: () -> Unit,
    answer: suspend (BrowseSheetAction) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val handle by rememberUpdatedState(onHandle)
    val latestAnswer by rememberUpdatedState(answer)

    SideEffect(request) {
        if (request != null) {
            handle()
            scope.launch { latestAnswer(request) }
        }
    }
}
