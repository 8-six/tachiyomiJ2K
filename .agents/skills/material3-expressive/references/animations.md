# Animation recipes

Contents: [Which API](#which-api) · [Press shape morph](#press-shape-morph) · [Toggle and group motion](#toggle-and-group-motion) · [Show and hide](#show-and-hide) · [Collapse a section](#collapse-a-section) · [Expand truncated content](#expand-truncated-content) · [List changes](#list-changes) · [FAB that shrinks on scroll](#fab-that-shrinks-on-scroll) · [FAB menu](#fab-menu) · [Loading and progress](#loading-and-progress) · [Pull to refresh](#pull-to-refresh)

Specs come from `MaterialTheme.motionScheme` (see [motion.md](motion.md)). In the snippets, `val motion = MaterialTheme.motionScheme`.

## Which API

| Need | API |
| --- | --- |
| One value follows state | `animate*AsState` |
| Several values follow one state | `updateTransition` |
| Appear / disappear | `AnimatedVisibility` |
| Swap content | `AnimatedContent` (or `Crossfade` for a plain fade) |
| Container size follows content | `Modifier.animateContentSize` |
| Items add, remove, reorder in a lazy list | `Modifier.animateItem` |
| Gesture-driven, interruptible | `Animatable` |
| Shared element between layouts | [transitions.md](transitions.md#container-transform) |
| Loop | `rememberInfiniteTransition` |

## Press shape morph

The expressive components morph their corners on press and selection. Pass `shapes`; write no animation.

```kotlin
Button(onClick = onSave, shapes = ButtonDefaults.shapes()) { Text("Save") }

IconButton(onClick = onMore, shapes = IconButtonDefaults.shapes()) {
    Icon(Icons.Default.MoreVert, contentDescription = "More")
}
```

Token values: small button pressed corner 8 dp, selected 12 dp. Toggle icon buttons use `IconButtonDefaults.toggleableShapes()`. Never animate letter spacing or text size during a shape morph.

For your own surface, animate the corner yourself:

```kotlin
val interaction = remember { MutableInteractionSource() }
val pressed by interaction.collectIsPressedAsState()
val corner by animateDpAsState(if (pressed) 8.dp else 20.dp, motion.fastSpatialSpec(), label = "corner")

Box(
    Modifier
        .graphicsLayer { shape = RoundedCornerShape(corner); clip = true }
        .background(MaterialTheme.colorScheme.secondaryContainer)
        .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
)
```

## Toggle and group motion

A standard `ButtonGroup` widens the pressed button and squeezes its neighbours; with `ToggleButton` the shape also morphs when checked. Both come from the library, see [components.md](components.md#button-groups).

## Show and hide

```kotlin
AnimatedVisibility(
    visible = hasSelection,
    enter = slideInVertically(motion.defaultSpatialSpec()) { it } + fadeIn(motion.fastEffectsSpec()),
    exit = slideOutVertically(motion.fastSpatialSpec()) { it } + fadeOut(motion.fastEffectsSpec()),
) { SelectionToolbar() }
```

Exit faster than enter. `AnimatedVisibility` removes the content afterwards, so it leaves the accessibility tree; fading alpha alone does not.

## Collapse a section

J2K behavior (seen in the video): tap a category header, its grid fades out where it is in about 100 to 150 ms, then the rest of the list slides up; the header gets a brief highlight and the chevron flips.

```kotlin
val motion = MaterialTheme.motionScheme

LazyColumn {
    categories.forEach { category ->
        stickyHeader(key = "h-${category.id}") {
            CategoryHeader(category.name, category.expanded, onToggle = { toggle(category) })
        }
        if (category.expanded) {
            items(category.rows, key = { it.id }) { row ->
                Box(
                    Modifier.animateItem(
                        fadeInSpec = motion.defaultEffectsSpec(),
                        placementSpec = motion.defaultSpatialSpec(),
                        fadeOutSpec = motion.fastEffectsSpec(),
                    )
                ) { RowContent(row) }
            }
        }
    }
}

// inside CategoryHeader, so each section rotates on its own
val chevron by animateFloatAsState(
    if (expanded) 0f else 180f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "chevron",
)
Icon(Icons.Default.ExpandLess, null, Modifier.graphicsLayer { rotationZ = chevron })
```

`animateItem` needs stable `key`s. Do not wrap a whole lazy section in `AnimatedVisibility`.

## Expand truncated content

J2K behavior: tapping the description's chevron turns the one-row tag strip into a wrapped block of all tags while the content below cross-fades and moves down, about 300 ms.

```kotlin
var expanded by rememberSaveable { mutableStateOf(false) }

Column(Modifier.animateContentSize(motion.defaultSpatialSpec())) {
    Text(description, maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
    AnimatedContent(
        targetState = expanded,
        transitionSpec = {
            fadeIn(tween(200, delayMillis = 90)) togetherWith fadeOut(tween(90))
        },
        label = "tags",
    ) { open ->
        if (open) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { tags.forEach { Tag(it) } }
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(tags) { Tag(it) } }
    }
}
```

`animateContentSize` goes **before** size modifiers in the chain.

## List changes

`Modifier.animateItem()` on each lazy item (with stable keys) animates insert, delete, sort and filter. Pass the scheme specs as above. For swipe actions use `SwipeToDismissBox`.

## FAB that shrinks on scroll

J2K behavior: the "Capítulo 30" extended FAB shrinks to just the play icon when the chapter list scrolls.

```kotlin
val listState = rememberLazyListState()
val expanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

ExtendedFloatingActionButton(
    onClick = onResume,
    expanded = expanded,
    icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Resume") },
    text = { Text("Chapter 30") },
)
```

`derivedStateOf` avoids recomposing on every scroll pixel. To hide a FAB instead, use `Modifier.animateFloatingActionButton(visible, alignment = Alignment.BottomEnd)`.

## FAB menu

One FAB that opens 2 to 6 related actions; the FAB morphs into a close button. Always add `BackHandler`.

```kotlin
var open by rememberSaveable { mutableStateOf(false) }
BackHandler(open) { open = false }

FloatingActionButtonMenu(
    expanded = open,
    button = {
        ToggleFloatingActionButton(checked = open, onCheckedChange = { open = it }) {
            val icon by remember { derivedStateOf { if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.Add } }
            Icon(
                painter = rememberVectorPainter(icon),
                contentDescription = if (open) "Close menu" else "Open menu",
                modifier = Modifier.animateIcon({ checkedProgress }),
            )
        }
    },
) {
    actions.forEach { action ->
        FloatingActionButtonMenuItem(
            onClick = { open = false; action.run() },
            icon = { Icon(action.icon, contentDescription = null) },
            text = { Text(action.label) },
        )
    }
}
```

The official sample adds a tooltip, `stateDescription` and keyboard focus handling; copy those for production.

## Loading and progress

| Situation | Component |
| --- | --- |
| Short indeterminate wait (roughly under 5 s) | `LoadingIndicator()` or `ContainedLoadingIndicator()` (both still `@ExperimentalMaterial3ExpressiveApi` in 1.5.0) |
| Longer or measurable work | `LinearWavyProgressIndicator(progress = { p })`, `CircularWavyProgressIndicator(progress = { p })` |
| Dense screen where the wave is noise | `LinearProgressIndicator`, `CircularProgressIndicator` |
| Page or list first load | [skeleton](transitions.md#skeleton-loaders) |

```kotlin
val shown by animateFloatAsState(progress, ProgressIndicatorDefaults.ProgressAnimationSpec, label = "p")
LinearWavyProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth())
```

## Pull to refresh

```kotlin
val state = rememberPullToRefreshState()
PullToRefreshBox(
    state = state,
    isRefreshing = refreshing,
    onRefresh = onRefresh,
    indicator = {
        PullToRefreshDefaults.LoadingIndicator(
            state = state,
            isRefreshing = refreshing,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    },
) { FeedList() }
```

Offer a non-gesture way to refresh too (an app bar action).

Sources: androidx material3 samples (`FloatingActionButtonMenuSamples.kt`, `PullToRefreshSamples.kt`) · https://developer.android.com/develop/ui/compose/animation/quick-guide
