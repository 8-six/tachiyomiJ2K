# Components

Contents: [Choose by job](#choose-by-job) · [Buttons](#buttons) · [Button groups](#button-groups) · [Split button](#split-button) · [Toolbars](#toolbars) · [App bars](#app-bars) · [Navigation bar and rail](#navigation-bar-and-rail) · [Lists](#lists) · [Menus](#menus) · [Sheets](#sheets) · [Search](#search) · [Text fields, chips, pickers](#text-fields-chips-pickers) · [Carousel](#carousel)

Signatures below were checked against material3 `1.5.0-beta01` API files and androidx-main. Verify in your version.

## Choose by job

| Job | Use | Instead of |
| --- | --- | --- |
| Main action | `Button(shapes = ButtonDefaults.shapes())`, larger height for heroes | plain `Button` |
| On/off action | `ToggleButton` | hand-made selected button |
| Single choice, 2 to 5 options | connected `ToggleButton` row | `SegmentedButton` |
| Action + related options | `SplitButtonLayout` | button next to an icon menu |
| 2 to 6 actions behind one FAB | `FloatingActionButtonMenu` | speed-dial libraries |
| Actions for the current content | `HorizontalFloatingToolbar` / `FlexibleBottomAppBar` | `BottomAppBar` |
| Page title with subtitle | `MediumFlexibleTopAppBar`, `LargeFlexibleTopAppBar` | `LargeTopAppBar` |
| Grouped rows | `SegmentedListItem` | cards with dividers |
| Short wait | `LoadingIndicator` | circular spinner |
| Navigation | `ShortNavigationBar`, `WideNavigationRail` | `NavigationBar`, `ModalNavigationDrawer` |
| Text input | `TextField(state = …)` | `value` / `onValueChange` overloads |

## Buttons

Five sizes: XS (32 dp high), S (40 dp, default), M, L, XL. Scale padding, icon and text together:

```kotlin
val height = ButtonDefaults.MediumContainerHeight
Button(
    onClick = onStart,
    modifier = Modifier.heightIn(height),
    shapes = ButtonDefaults.shapesFor(height),
    contentPadding = ButtonDefaults.contentPaddingFor(height),
) {
    Icon(Icons.Default.PlayArrow, null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
    Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(height)))
    Text("Start", style = ButtonDefaults.textStyleFor(height))
}
```

Emphasis order: filled (one per screen) → tonal → outlined → text. Icon-only buttons get a `contentDescription` and a tooltip.

## Button groups

Standard group (pressed item grows, overflow into a menu):

```kotlin
ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(it) }) {
    clickableItem(onClick = onReply, label = "Reply")
    toggleableItem(checked = starred, label = "Star", onCheckedChange = { starred = it })
}
```

Connected group (single select):

```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
    options.forEachIndexed { i, label ->
        ToggleButton(
            checked = selected == i,
            onCheckedChange = { selected = i },
            modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            shapes = when (i) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            },
        ) { Text(label) }
    }
}
```

Token values (small): height 40 dp, 2 dp between, inner corner 8 dp, selected item fully round.

## Split button

```kotlin
var open by remember { mutableStateOf(false) }
Box {
    SplitButtonLayout(
        leadingButton = { SplitButtonDefaults.LeadingButton(onClick = onSave) { Text("Save") } },
        trailingButton = {
            SplitButtonDefaults.TrailingButton(
                checked = open,
                onCheckedChange = { open = it },
                modifier = Modifier.semantics { contentDescription = "More save options" },
            ) { Icon(Icons.Default.KeyboardArrowDown, null) }
        },
    )
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) { /* items */ }
}
```

The 1.5.0 release notes mention a `SplitButton` name, but the API files still expose `SplitButtonLayout`.

## Toolbars

Floating pill over content; hides on scroll.

```kotlin
val scroll = FloatingToolbarDefaults.exitAlwaysScrollBehavior(exitDirection = FloatingToolbarExitDirection.Bottom)
Scaffold(modifier = Modifier.nestedScroll(scroll)) { padding ->
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = padding) { /* ... */ }
        HorizontalFloatingToolbar(
            expanded = true,
            scrollBehavior = scroll,
            modifier = Modifier.align(Alignment.BottomCenter)
                .offset(y = -FloatingToolbarDefaults.ScreenOffset),
        ) {
            IconButton(onClick = onFilter) { Icon(Icons.Default.FilterList, "Filter") }
            IconButton(onClick = onSort) { Icon(Icons.AutoMirrored.Filled.Sort, "Sort") }
        }
    }
}
```

Height 64 dp, 16 dp from screen edges. Use `VerticalFloatingToolbar` on wide windows. There is an overload with a `floatingActionButton` slot.

## App bars

| Bar | Scroll behavior | Use |
| --- | --- | --- |
| `TopAppBar` | `TopAppBarDefaults.enterAlwaysScrollBehavior()` or pinned | most screens, dense screens |
| `MediumFlexibleTopAppBar` / `LargeFlexibleTopAppBar` | `exitUntilCollapsedScrollBehavior()` | top-level or detail titles with subtitle |
| `FlexibleBottomAppBar` | exit-always | a few evenly spaced actions |

```kotlin
val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
Scaffold(
    modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
    topBar = {
        LargeFlexibleTopAppBar(
            title = { Text("Library") },
            subtitle = { Text("42 series") },
            actions = { /* icon buttons */ },
            scrollBehavior = scroll,
        )
    },
) { padding -> LazyColumn(contentPadding = padding) { /* ... */ } }
```

Small app bar container height is 64 dp.

## Navigation bar and rail

```kotlin
ShortNavigationBar {
    destinations.forEach { d ->
        ShortNavigationBarItem(
            selected = d == current,
            onClick = { current = d },
            icon = { Icon(d.icon, contentDescription = null) },
            label = { Text(d.label) },
        )
    }
}
```

`ShortNavigationBar` is 64 dp (the tall variant is 80). Rail: `WideNavigationRail` / `ModalWideNavigationRail` with `rememberWideNavigationRailState()`; call `state.expand()` / `collapse()` and pass `railExpanded = state.targetValue == WideNavigationRailValue.Expanded` to each `WideNavigationRailItem`. Always label destinations.

## Lists

Segmented group (expressive):

```kotlin
Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
    rows.forEachIndexed { i, row ->
        SegmentedListItem(
            onClick = row.onClick,
            shapes = ListItemDefaults.segmentedShapes(index = i, count = rows.size),
            colors = ListItemDefaults.segmentedColors(),
            leadingContent = { Icon(row.icon, null) },
            supportingContent = row.summary?.let { { Text(it) } },
        ) { Text(row.title) }
    }
}
```

Overloads exist for `selected` + `onClick` (single choice) and `checked` + `onCheckedChange` (multi choice). In a `LazyColumn`, use `verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)` and compute shapes per group, not per whole list.

Default heights: 56 / 72 / 88 dp for one / two / three lines; icon 24 dp (20 expressive), avatar 40 dp, image 56 dp. For denser rows see [compact-thin.md](compact-thin.md#list-rows).

## Menus

Plain `DropdownMenu` + `DropdownMenuItem` still works. Expressive grouped menus:

```kotlin
val interaction = remember { MutableInteractionSource() }
DropdownMenuPopup(expanded = open, onDismissRequest = { open = false }) {
    DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 2), interactionSource = interaction) {
        CheckableDropdownMenuItem(
            checked = incognito,
            onCheckedChange = { incognito = it },
            text = { Text("Incognito mode") },
            supportingText = { Text("Pauses reading history") },
            shapes = MenuDefaults.itemShape(0, 1),
        )
    }
    Spacer(Modifier.height(MenuDefaults.GroupSpacing))
    DropdownMenuGroup(shapes = MenuDefaults.groupShape(1, 2), interactionSource = interaction) {
        DropdownMenuItem(text = { Text("Settings") }, onClick = onSettings)
    }
}
```

Use `SelectableDropdownMenuItem` for single choice inside a menu.

## Sheets

```kotlin
val state = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
)
if (show) {
    ModalBottomSheet(onDismissRequest = { show = false }, sheetState = state) { FilterContent() }
}
```

`rememberBottomSheetState` needs `@OptIn(ExperimentalMaterial3Api::class)`. In 1.5.0 the sheet no longer drops `PartiallyExpanded` on its own; choose `enabledValues`. For a sheet that stays peeking use `BottomSheetScaffold`.

## Search

```kotlin
val searchState = rememberSearchBarState()
val query = rememberTextFieldState()
val input = @Composable {
    SearchBarDefaults.InputField(
        textFieldState = query,
        searchBarState = searchState,
        onSearch = { onSearch(it) },
        placeholder = { Text("Search library") },
    )
}
SearchBar(state = searchState, inputField = input)
ExpandedFullScreenSearchBar(state = searchState, inputField = input) { Results(query.text) }
```

On large windows use an expanded docked search bar. `AppBarWithSearch` is still experimental in 1.5.0.

## Text fields, chips, pickers

- Text: `TextField(state = rememberTextFieldState())`; the value/`onValueChange` overloads are deprecated from 1.6.0-alpha01. Expressive styling: `TextFieldDefaults.roundedShape`, `TextFieldDefaults.tonalColors()`, `TextFieldLabelPosition`. Passwords: `SecureTextField`.
- Connected fields: stack related fields with 2 dp gaps and large outer / small inner corners.
- Chips: `FilterChip` and `InputChip` morph shape; people input chips are fully round.
- Scroll fields (wheel-style number input, scroll or type, finite or looping): `ScrollField`. Time pickers have a scroll variant.

## Carousel

```kotlin
val state = rememberCarouselState { items.size }
HorizontalMultiBrowseCarousel(state = state, preferredItemWidth = 160.dp, itemSpacing = 8.dp) { i ->
    AsyncImage(items[i].cover, items[i].title, Modifier.maskClip(MaterialTheme.shapes.extraLarge))
}
```

Variants: `HorizontalCenteredHeroCarousel`, `HorizontalUncontainedCarousel`. (`AsyncImage` is from Coil.)

Sources: https://m3.material.io/blog/building-with-m3-expressive · https://m3.material.io/blog/2026-wrapped · https://developer.android.com/jetpack/androidx/releases/compose-material3 · androidx material3 samples and API files.
