# Compact and thin style (Tachiyomi J2K)

Use this when the user wants M3 Expressive that is **not** roomy and bold: utility apps, libraries, readers, long lists, settings. Modelled on a screen recording of Tachiyomi J2K (dark, teal accent, Portuguese UI; studied from still frames) and on extra screenshots of a J2K-style app.

Contents: [The idea](#the-idea) · [Keep and drop](#keep-and-drop) · [Sizes](#sizes) · [Theme](#theme) · [Library grid](#library-grid) · [Section header](#section-header) · [List rows](#list-rows) · [Settings](#settings) · [Filter and options sheets](#filter-and-options-sheets) · [Detail screen](#detail-screen) · [Menus, toolbar, reader](#menus-toolbar-reader) · [Motion](#motion) · [Density rules](#density-rules)

## The idea

Content carries the screen; chrome is light. Expressive shows up as **structure** (segmented groups, connected buttons, one accent, shape change on selection, smooth continuity), not as size, weight or bounce.

## Keep and drop

| Keep | Drop or limit |
| --- | --- |
| Tonal surfaces, one accent | Large color blocks, several accents |
| Segmented groups with 2 dp gaps | Big cards with 24 dp padding |
| Connected button groups, chips | L and XL buttons |
| One small extended FAB that shrinks | Hero shapes, decorative `MaterialShapes` |
| Small primary-colored section labels | Emphasized or bold type on rows |
| `standard()` motion, fades | Bouncy springs on lists and navigation |
| Text button actions in sheets | Full-width filled buttons everywhere |

A large title is fine on a top-level screen (J2K shows "Biblioteca" large, regular weight, on the plain background, and it scrolls away). Sub-screens use a small bar.

## Sizes

"Token" rows are from androidx tokens. "Seen" rows are estimates from the screenshots assuming a 411 dp wide screen; treat them as starting points.

| Thing | Value | From |
| --- | --- | --- |
| Touch target | ≥ 48 dp | m3 density guidance |
| One-line row | 48 dp (library default 56) | this skill |
| Two-line row | 52–56 dp (default 72) | seen: about 52 |
| Gap inside a group | 2 dp | token (`SegmentedGap`) |
| Outer / inner corner of a group | 16 / 4 dp | token |
| Small button | 32 dp XS, 40 dp S | token |
| Filter chip | 32 dp, 8 dp corner, 18 dp icon | token |
| Cover grid gap and margin | about 8 dp | seen |
| Cover corner | 8–12 dp, 1 dp outline | seen |
| Floating toolbar | 64 dp | token |
| Extended FAB | 56 dp | seen |
| Sheet top corner | 28 dp | token (extraLarge) |
| Row title / secondary text | `bodyMedium` 14 sp / `bodySmall` 12 sp | this skill |

## Theme

```kotlin
@Composable
fun CompactTheme(colorScheme: ColorScheme, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.standard(),
        content = content,
    )
}
```

"Thin" comes from regular weight (400) for titles and rows, medium only for labels and the selected item. If the brand font has a light cut, use it for large titles only; never light weight below 16 sp. Do not shrink text sizes to get density.

## Library grid

Seen in the video: 2 columns (user-adjustable), small gaps, title and author **over** the cover on a bottom gradient, unread count and language badges at the top start, thin outline around covers.

```kotlin
LazyVerticalGrid(
    columns = GridCells.Fixed(columns),            // let the user choose
    contentPadding = PaddingValues(8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    items(series, key = { it.id }) { s ->
        Box(
            Modifier.aspectRatio(2f / 3f)
                .clip(MaterialTheme.shapes.medium)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                .clickable { onOpen(s) }
        ) {
            AsyncImage(s.cover, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                    .padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 6.dp)
            ) {
                Text(s.title, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(s.author, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (s.unread > 0) Badge(
                Modifier.align(Alignment.TopStart).padding(4.dp),
                containerColor = MaterialTheme.colorScheme.primary,
            ) { Text("${s.unread}") }
        }
    }
}
```

White on a scrim over artwork is the one place for literal colors. Offer layouts as a setting: list, compact grid, comfortable grid, covers only.

## Section header

A single thin row, not a card: chevron and name on the start, sort and refresh on the end. Collapsing is in [animations.md](animations.md#collapse-a-section).

```kotlin
Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onToggle).padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(Icons.Default.ExpandLess, null, Modifier.size(18.dp).graphicsLayer { rotationZ = chevron })
    Spacer(Modifier.width(8.dp))
    Text(name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
    TextButton(onClick = onSort) {
        Text(sortLabel, style = MaterialTheme.typography.labelMedium)
        Icon(Icons.Default.ArrowDownward, null, Modifier.size(16.dp))
    }
    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Refresh") }
}
```

## List rows

Icon or small thumbnail (40 × 56 dp), two lines of small text, one trailing icon action.

```kotlin
Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
    chapters.forEachIndexed { i, c ->
        SegmentedListItem(
            onClick = { onRead(c) },
            shapes = ListItemDefaults.segmentedShapes(i, chapters.size),
            colors = ListItemDefaults.segmentedColors(),
            modifier = Modifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            supportingContent = { Text(c.date, style = MaterialTheme.typography.bodySmall) },
            trailingContent = {
                IconButton(onClick = { onDownload(c) }) { Icon(Icons.Default.Download, "Download") }
            },
        ) { Text(c.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}
```

Why `heightIn` works: in androidx-main `ListItem.kt`, the expressive list items (`SegmentedListItem`, clickable `ListItem`) apply their default minimum height only when the parent passes none. The older `ListItem(headlineContent = ...)` takes the larger of the two, so it cannot shrink. Read from source on main; measure in your version.

For very long lists use `LazyColumn` and compute shapes per date or group. Flat rows with no container are also right here (J2K's extension list).

## Settings

Root: rows with a round tonal icon, title, one-line summary, in groups. Sub-page: small primary section label, then a segmented group of two-line rows with a trailing `Switch`.

```kotlin
@Composable
fun SettingsSection(label: String, items: List<SwitchSetting>) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
    Column(
        Modifier.padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        items.forEachIndexed { i, s ->
            SegmentedListItem(
                checked = s.checked,
                onCheckedChange = s.onChange,
                enabled = s.disabledReason == null,
                shapes = ListItemDefaults.segmentedShapes(i, items.size),
                supportingContent = { Text(s.disabledReason ?: s.summary, style = MaterialTheme.typography.bodySmall) },
                trailingContent = { Switch(checked = s.checked, onCheckedChange = null) },
            ) { Text(s.title, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
```

A disabled row says why in its summary ("needs non-uniform covers" in the reference).

## Filter and options sheets

Seen in J2K: tapping the current nav tab raises a low sheet above the nav bar with a row of outlined **connected** filter pairs ("Not started | In progress", "Unread | Read") and two text actions; dragging up reveals more. A second sheet has tabs (Display, Badges, Categories), a gear, radio rows with the radio at the end, a slider with "Reset", and switches.

A tri-state filter pair:

```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
    listOf(Filter.NotStarted, Filter.InProgress).forEachIndexed { i, f ->
        OutlinedToggleButton(
            checked = selected == f,
            onCheckedChange = { on -> selected = if (on) f else null },
            shapes = if (i == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                     else ButtonGroupDefaults.connectedTrailingButtonShapes(),
            modifier = Modifier.heightIn(min = ButtonDefaults.ExtraSmallContainerHeight),
            contentPadding = ButtonDefaults.ExtraSmallContentPadding,
        ) { Text(f.label, style = MaterialTheme.typography.labelMedium) }
    }
}
```

Layout tiles: four equal tiles in a row, each a tiny preview plus label; the selected one gets a 2 dp primary border and a check badge. Long filter sheets keep Reset / Save / Apply pinned at the bottom.

## Detail screen

Seen: blurred, dimmed cover as header backdrop; cover about 80 dp wide beside title, author, status and source with small icons; a row of four icon-over-label actions; two-line description fading out with a chevron; a horizontal tag strip; chapter count with a filter icon; two-line chapter rows with a download circle; extended FAB that shrinks to its icon on scroll.

```kotlin
Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
    actions.forEach { a ->
        Column(
            Modifier.weight(1f).clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = a.onClick).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(a.icon, null, Modifier.size(20.dp),
                tint = if (a.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(a.label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
```

Backdrop: `AsyncImage(..., Modifier.matchParentSize().blur(20.dp))` with a gradient to `surface` on top (`blur` draws only on Android 12+; add the gradient everywhere).

## Menus, toolbar, reader

- Overflow menu anchored at the top end, items with an icon and, where useful, a second line ("Incognito mode / Pauses history").
- Edit forms in a sheet: close icon and small Save button in the header, connected filled fields with 2 dp gaps, the original value as a hint with a restore icon, a discard dialog on dirty close.
- Reader: bar with title and subtitle, two floating rows at the bottom (previous, progress slider pill, next; then mode, play, settings), search with a "2/29" counter and up/down.
- Tracking: a sheet of outlined cards, each a small table of three tappable cells (status, chapter, score) over two dates.

## Motion

Quick and flat. Timings read from 10 fps frames, so ± 100 ms:

| Moment | Behavior | About |
| --- | --- | --- |
| Nav tab switch | fade out to blank, fade in | 200 ms |
| Open a settings page | old fades and shifts slightly to the start, new fades in | 300 ms |
| Overflow menu | fade + slight scale from the anchor | 200 ms |
| Collapse category | content fades, then list moves up | 150 ms + slide |
| Expand tags | cross-fade and grow | 300 ms |
| Tracking sheet | slides up over a scrim | 400–500 ms |
| Peek sheet to full screen | follows the finger, corners flatten | gesture |

Code for each is in [transitions.md](transitions.md) and [animations.md](animations.md).

## Density rules

From m3 density guidance ([density](https://m3.material.io/foundations/layout/grids-spacing/density)):

- Get density from layout first (more columns, less padding), then from component density. Density steps 0, -1, -2, -3 take about 4 dp off height per step.
- Never make a target smaller than 48 × 48 dp by default. A 32 dp visual inside a 48 dp target is fine. Do not set `LocalMinimumInteractiveComponentSize` to 0.
- Keep text size. Let text scale to 200% and rows grow: use `heightIn(min = …)`, never `height(…)`.
- Do not densify dialogs, snackbars or menus, where focus or alerting matters.
- Dense suits data-heavy views (lists, tables, long forms). Let people choose it, and do not switch density by itself on rotation or window size.
