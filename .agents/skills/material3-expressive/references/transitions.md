# Screen and container transitions

Contents: [Pick the pattern](#pick-the-pattern) · [What makes it good](#what-makes-it-good) · [Container transform](#container-transform) · [Forward and backward](#forward-and-backward) · [Lateral](#lateral) · [Top level](#top-level) · [Enter and exit](#enter-and-exit) · [Skeleton loaders](#skeleton-loaders) · [Predictive back](#predictive-back)

m3.material.io states that its transition patterns still use easing and duration, not springs. Keep them calm: no bouncy springs on a screen change.

## Pick the pattern

| Relationship between the two states | Pattern | Motion |
| --- | --- | --- |
| An element becomes the detail (card, image, FAB, search box, mini player) | Container transform | Bounds grow from the element |
| One level deeper or back (list → detail, settings page) | Forward and backward | Short horizontal slide + fade |
| Peers (tabs, pager, gallery) | Lateral | Full-width slide together, **no fade** |
| Top-level destinations (nav bar or rail) | Top level (fade through) | Old fades out fully, then new fades in |
| A component appears over the screen (menu, dialog, snackbar, sheet) | Enter and exit | Expands away from the nearest screen edge |
| Loading → loaded | Skeleton | Pulsing placeholders, then quick fade in |

Never: lateral slides between hierarchy levels or nav bar destinations (implies a swipe that is not there, and fights carousel and swipe-to-dismiss gestures); enter-from-bottom for hierarchy navigation; container transform on deep utility hierarchies such as settings.

## What makes it good

- **Clean fades:** fade the old content fully out before the new fades in. Overlapping half-transparent content looks messy. If a cross fade is unavoidable, make it very short and hide it in the fastest part.
- **One direction:** group elements and move them on one axis. Only important things (a hero image) stay persistent.
- **Stable layout:** no content popping in and pushing things around; reserve space.
- **Consistent:** same pattern for the same kind of navigation everywhere.
- **No jump cuts** by default, unless raw speed matters (a menu in a productivity tool).
- **Follow accessibility settings:** with reduced motion, subtle fades only.
- Don't slowly fade a sheet as it slides in or out.

## Container transform

Expressive, strongest link between elements. Use for hero moments and shallow hierarchies.

Compose: `SharedTransitionLayout` around `AnimatedContent` (or `NavDisplay`), `sharedBounds` on both containers, `sharedElement` on content that is identical (the cover image).

```kotlin
var selected by remember { mutableStateOf<Item?>(null) }
val boundsSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()
val bounds = BoundsTransform { _, _ -> boundsSpec }

SharedTransitionLayout {
    AnimatedContent(
        targetState = selected,
        transitionSpec = { fadeIn(tween(200, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
        label = "list-detail",
    ) { item ->
        if (item == null) {
            ItemList { row ->
                Card(
                    onClick = { selected = row },
                    modifier = Modifier.sharedBounds(
                        rememberSharedContentState("container-${row.id}"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = bounds,
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                    ),
                ) {
                    Cover(row, Modifier.sharedElement(
                        rememberSharedContentState("cover-${row.id}"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = bounds,
                    ))
                }
            }
        } else {
            BackHandler { selected = null }
            Detail(
                item,
                Modifier.sharedBounds(
                    rememberSharedContentState("container-${item.id}"),
                    animatedVisibilityScope = this@AnimatedContent,
                    boundsTransform = bounds,
                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                ),
            )
        }
    }
}
```

`ItemList`, `Cover`, `Detail` are your composables. `sharedElement` and `sharedBounds` exist only inside a `SharedTransitionScope`: in another function, pass the scope in and use `with(sharedTransitionScope) { }`.

- `sharedElement` = same content, only the target is drawn. `sharedBounds` = different content sharing an area; both sides visible, with `enter`/`exit`.
- Keys must be unique and stable (include the item id).
- Put anything that must **not** be shared before the shared modifier in the chain.
- Text: use `sharedBounds` + `scaleToBounds()` so lines do not reflow mid-animation. Use `RemeasureToBounds` when the two bounds have different aspect ratios.
- `Modifier.skipToLookaheadSize()` on a child stops it reflowing while the container grows.
- UI that must stay above the moving element (bottom bar, FAB): `Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)` plus `animateEnterExit()`.
- With Navigation 3, wrap `NavDisplay` in `SharedTransitionLayout` and use `LocalNavAnimatedContentScope.current` as the `animatedVisibilityScope`.

## Forward and backward

Android style: slide a short distance while fading. m3 says to prefer the platform or library default. When you need your own, this mirrors `HorizontalSharedAxisNavigationTransitions` from material3 1.6.0 alpha (slide 20% of width, 90 ms linear fade delayed 50 ms):

```kotlin
val fade = tween<Float>(durationMillis = 90, delayMillis = 50, easing = LinearEasing)
val slide = tween<IntOffset>(durationMillis = 300, easing = FastOutSlowInEasing) // 300 ms is this skill's choice

val forward: ContentTransform =
    (slideInHorizontally(slide) { it / 5 } + fadeIn(fade)) togetherWith
        (slideOutHorizontally(slide) { -it / 5 } + fadeOut(fade))
val backward: ContentTransform =
    (slideInHorizontally(slide) { -it / 5 } + fadeIn(fade)) togetherWith
        (slideOutHorizontally(slide) { it / 5 } + fadeOut(fade))

NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    transitionSpec = { forward },
    popTransitionSpec = { backward },
    predictivePopTransitionSpec = { backward },
    entryProvider = entryProvider { /* ... */ },
)
```

Navigation Compose 2: the same pieces go in `enterTransition`, `exitTransition`, `popEnterTransition`, `popExitTransition` on `NavHost`.

On material3 1.6.0-alpha01+ use the built-in `HorizontalSharedAxisNavigationTransitions` (`forwardTransform()`, `backwardTransform()`, `predictiveBackTransform(...)`). It is alpha: check the signature in your version.

## Lateral

Tabs and pagers. Content moves as one strip; no fade, no parallax.

```kotlin
val pager = rememberPagerState { tabs.size }
val scope = rememberCoroutineScope()

PrimaryTabRow(selectedTabIndex = pager.currentPage) {
    tabs.forEachIndexed { i, title ->
        Tab(
            selected = pager.currentPage == i,
            onClick = { scope.launch { pager.animateScrollToPage(i) } },
            text = { Text(title) },
        )
    }
}
HorizontalPager(state = pager) { page -> TabContent(page) }
```

## Top level

Nav bar and rail destinations are unrelated, so nothing connects them: fade out, short blank, fade in (the library version also scales slightly on both sides). This mirrors `FadeThroughNavigationTransitions` (1.6.0 alpha):

```kotlin
AnimatedContent(
    targetState = destination,
    transitionSpec = {
        (fadeIn(tween(210, delayMillis = 90, easing = LinearEasing)) +
            scaleIn(tween(210, delayMillis = 90), initialScale = 0.8f)) togetherWith
            (fadeOut(tween(90)) + scaleOut(tween(90), targetScale = 1.05f))
    },
    label = "top-level",
) { Destination(it) }
```

For dense utility apps drop the scale and keep only the two fades, which is what J2K does. Back from settings uses the same quick fade.

## Enter and exit

Android components expand and collapse along x or y; avoid scale/z-axis motion, which implies elevation change. Direction follows position: a top menu expands downward, a bottom snackbar upward, a nav drawer from the left, sheets and keyboard from the bottom.

Use the component's built-in motion (`DropdownMenu`, `DropdownMenuPopup`, `ModalBottomSheet`, `SnackbarHost`, dialogs). For your own:

```kotlin
val motion = MaterialTheme.motionScheme
AnimatedVisibility(
    visible = show,
    enter = expandVertically(motion.defaultSpatialSpec(), expandFrom = Alignment.Top) +
        fadeIn(motion.fastEffectsSpec()),
    exit = shrinkVertically(motion.fastSpatialSpec(), shrinkTowards = Alignment.Top) +
        fadeOut(motion.fastEffectsSpec()),
) { FilterPanel() }
```

Bars that hide on scroll are also this pattern: see scroll behaviors in [components.md](components.md#app-bars).

J2K examples: overflow menu, bottom sheet, peeking sheet that becomes a full screen.

The last one is a container transform done with a sheet: a peek strip with two tabs sits above the nav bar; dragging up expands it, the top corners flatten, and the strip turns into a top app bar with close, search and filter actions. Build it with `BottomSheetScaffold` (`sheetPeekHeight`), and drive header alpha and corner radius from the sheet's drag progress.

## Skeleton loaders

Placeholders shaped like the final layout, with a gentle pulse from top start to bottom end; fade real content in quickly. Same sizes as the content, so nothing jumps.

```kotlin
val alpha by rememberInfiniteTransition(label = "skeleton").animateFloat(
    initialValue = 0.4f, targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "pulse",
)
val color = MaterialTheme.colorScheme.surfaceContainerHigh

Crossfade(targetState = items, animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) { list ->
    if (list == null) Column {
        repeat(8) {
            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp, vertical = 4.dp)
                .graphicsLayer { this.alpha = alpha }
                .background(color, MaterialTheme.shapes.medium))
        }
    } else ContentList(list)
}
```

## Predictive back

- Use supported back APIs (`NavDisplay`, `NavHost`, `BackHandler`, `PredictiveBackHandler`, activity 1.6.0+). Never intercept back with key events.
- Cross-activity and back-to-home animations are on by default on Android 15+ for migrated apps.
- Never intercept back at the root unless there is something to close; it kills back-to-home.
- Library behavior (1.6.0 alpha, shared axis): the outgoing screen shrinks by up to 15% following the gesture while the previous screen shows behind a scrim (alpha 0.2 light, 0.8 dark).
- Custom progress-driven effect:

```kotlin
var progress by remember { mutableFloatStateOf(0f) }
PredictiveBackHandler(enabled = open) { events ->
    try {
        events.collect { progress = it.progress }
        onClose()
    } catch (e: CancellationException) {
        throw e
    } finally {
        progress = 0f
    }
}
Surface(Modifier.graphicsLayer {
    val s = 1f - 0.1f * progress
    scaleX = s; scaleY = s
}) { PanelContent() }
```

Sources: https://m3.material.io/styles/motion/transitions/transition-patterns · https://m3.material.io/styles/motion/transitions/applying-transitions · https://developer.android.com/develop/ui/compose/animation/shared-elements · https://developer.android.com/guide/navigation/navigation-3/animate-destinations · androidx `NavigationTransitions.kt`.
