# Layout and adaptive design

Contents: [Scaffold](#scaffold) · [Breakpoints](#breakpoints) · [Panes](#panes) · [Navigation](#navigation) · [Adapting a layout](#adapting-a-layout) · [Spacing](#spacing) · [Containment](#containment) · [Insets](#insets)

## Scaffold

The expressive layout scaffold has three kinds of region: **bars** (top, bottom), **rails** (side), **panes** (content).

## Breakpoints

| Width | Range (dp) | Typical |
| --- | --- | --- |
| compact | < 600 | phone portrait |
| medium | 600–839 | unfolded, small tablet portrait |
| expanded | 840–1199 | tablet landscape, small window |
| large | 1200–1599 | desktop |
| extra-large | ≥ 1600 | large desktop |

Decide from the **window** size, not the device. Android also has compact / medium / expanded height classes.

## Panes

| Window | Panes |
| --- | --- |
| compact | 1 |
| medium | 1 (recommended), 2 only for low-density content |
| expanded, large | 1 or 2 (2 recommended) |
| extra-large | 1 to 3 |

Keep running text at about 40 to 60 characters per line; widen margins or add a pane instead of stretching lines.

List and detail with material3-adaptive (needs `@OptIn(ExperimentalMaterial3AdaptiveApi::class)`):

```kotlin
val navigator = rememberListDetailPaneScaffoldNavigator<Long>()
val scope = rememberCoroutineScope()

NavigableListDetailPaneScaffold(
    navigator = navigator,
    listPane = {
        AnimatedPane {
            ItemList(onClick = { id -> scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, id) } })
        }
    },
    detailPane = { AnimatedPane { navigator.currentDestination?.contentKey?.let { Detail(it) } } },
)
```

With Navigation 3 the adaptive library offers list-detail scenes instead.

## Navigation

| Window | Navigation |
| --- | --- |
| compact | `ShortNavigationBar` (3 to 5 destinations), or modal wide rail for more |
| medium | collapsed `WideNavigationRail`, or short bar |
| expanded and up | `WideNavigationRail`, expanded |

`NavigationSuiteScaffold` (material3-adaptive-navigation-suite) switches for you:

```kotlin
NavigationSuiteScaffold(
    navigationSuiteItems = {
        destinations.forEach { d ->
            item(
                selected = d == current,
                onClick = { current = d },
                icon = { Icon(d.icon, contentDescription = null) },
                label = { Text(d.label) },
            )
        }
    },
) { Destination(current) }
```

## Adapting a layout

Ask, per region:
- **Reveal:** show what was hidden (a second pane, a rail label).
- **Divide:** split a pane in two.
- **Resize:** give the same content more or less room.
- **Reposition:** move it (FAB from bottom to rail).
- **Swap:** replace with an equivalent component (bottom sheet → menu, bar → rail). Never swap for something that does a different job.

## Spacing

8 dp grid with tokens: `space100` = 8 dp (so space25 = 2, space50 = 4, space150 = 12, space200 = 16, space300 = 24). The m3 site says components are still being moved onto these tokens. The material3 `1.5.0-beta01` API files list no public spacing scale, so define your own once:

```kotlin
object Space {
    val x25 = 2.dp; val x50 = 4.dp; val x100 = 8.dp; val x150 = 12.dp
    val x200 = 16.dp; val x300 = 24.dp
}
```

- Prefer container padding and `Arrangement.spacedBy` gaps over margins on children.
- Related things 2 to 8 dp apart; groups 16 to 24 dp apart.
- Spacing stays the same when text is scaled to 200%.

## Containment

Group related items on a shared surface and separate groups with space. Use `surfaceContainerLow … Highest` for levels, not shadows or lines. Segmented lists (2 dp gaps inside a group, large corners outside) are the expressive way to do this; see [components.md](components.md#lists).

## Insets

Draw edge to edge and pass the scaffold's `contentPadding` to the scrolling container, not to its parent:

```kotlin
Scaffold(topBar = { Bar() }) { padding ->
    LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) { /* ... */ }
}
```

Sources: https://m3.material.io/blog/2026-wrapped · https://m3.material.io/foundations/layout (scaffold, breakpoints, grids, spacing) · m3 I/O 2026 layout blog (May 19, 2026).
