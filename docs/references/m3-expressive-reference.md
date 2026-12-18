---
id: m3-expressive-reference
type: reference
status: active
scope: repo
updated: 2026-12-18
---

# Material 3 Expressive reference

Dec 16, 2026 · @Maurício Braz

## What M3 Expressive is

M3 Expressive is an evolution of Material 3, not a new version: Google says it is not deprecating M3
and this is not "M4". It adds new and updated components, spring-based motion, emphasized type
styles, a 35-shape library with shape morphing, and richer color use, all aimed at clearer hierarchy
and faster recognition of key actions
([Material blog, May 13, 2025](https://m3.material.io/blog/building-with-m3-expressive)).

In Jetpack Compose it lives in `androidx.compose.material3`. Version 1.5.0 (stable, Nov 18, 2026)
made most of it stable; the rest stays behind `@ExperimentalMaterial3ExpressiveApi`
([release notes](https://developer.android.com/jetpack/androidx/releases/compose-material3)).

### The research behind it

- **Scale:** 46 studies, more than 18,000 participants, hundreds of designs, starting in 2022
  ([Google Design](https://design.google/library/expressive-material-design-google-research)).
- **Methods:** eye tracking, surveys and focus groups on emotional response, preference experiments,
  and timed usability tests.
- **Speed:** people spotted key UI elements up to 4 times faster on expressive screens, across 10
  apps. A large Send button above the keyboard was found 4 times faster than a small one in the top
  bar.
- **Age:** expressive layouts removed the usual gap in fixation time, so people 45 and older
  performed on par with younger people.
- **Preference:** preferred by every age group, up to 87% among 18 to 24 year olds; rated higher on
  energetic, playful, creative and friendly.
- **Accessibility:** larger buttons and high-contrast containment helped people with varied motor
  and visual abilities; the team chose to exceed the standards for target size and contrast.

### Where it went wrong in testing

- A playlist redesign that dropped the familiar list and carousel structure looked modern but scored
  lower on usability.
- Removing text labels from email actions reduced usability.
- A strong minority preferred calmer versions. Conservative contexts, such as banking, may call for
  less expression than a media or messaging app.

The lesson the research draws: start from the user's critical journeys, never trade core function
for flourish, and keep familiar patterns.

## Principles: where to spend expression

Expression is a budget for guiding attention, not decoration spread evenly. Each screen has one
clear focal point; most of the app stays calm and familiar.

### The seven tactics

Material lists seven tactics, each an axis along which a component or layout can become more
expressive ([Material blog](https://m3.material.io/blog/building-with-m3-expressive)):

1. **Use a variety of shapes.** Mix round and square, classic and abstract shapes; break from the
   surrounding shape style to draw attention. Caution: smaller shapes make essential actions look
   less important.
2. **Apply rich and nuanced colors.** Use contrast between primary, secondary and tertiary roles and
   between surface tones to rank actions. Caution: without contrast, elements blend together.
3. **Guide attention with typography.** Emphasized styles, heavier weights and larger sizes for
   headlines, key actions and key numbers.
4. **Contain content for emphasis.** Group related content in containers; give the most important
   content space and the brightest surface. Caution: ungrouped information blends together.
5. **Add fluid and natural motion.** Spring motion, shape morph and surface effects on interaction.
6. **Leverage component flexibility.** Shift components and controls to fit context, screen size and
   posture.
7. **Combine tactics into hero moments.** One or two per product, on the most critical or emotional
   interaction. More than that overwhelms.

### Hierarchy per screen

The Material usability guide ranks each screen's elements and spends tactics in that order
([Usability: Applying M3 Expressive](https://m3.material.io/foundations/usability/applying-m-3-expressive)):

- **Primary goal:** largest size, primary color role, high contrast, placed low where the thumb
  reaches (an extra-large button above the navigation bar).
- **Supporting actions:** secondary color roles, smaller sizes, subtle containers, grouped as list
  items.
- **Secondary and tertiary screens** (reports, settings, history) use fewer tactics to cut cognitive
  load. Not every screen is a hero.

### Best practices from the same guide

- Avoid crowding the screen with many large or equally prominent elements: scale and placement
  create one focal point.
- Use different color roles for actions and for data, not primary and primary container for
  everything.
- Keep layouts calm: uniform shapes and sizes within a group, even spacing, no overlapping
  containers.
- Don't animate several things at once around a hero motion; keep text spacing stable while a shape
  morphs.
- Test and iterate: version 1 of the example app had no containment, similar sizes and inconsistent
  colors; version 2 grouped settings and used one extra-large button.

## Color

Expressive color means using more of the existing roles with intent, not adding new hex values:
contrast between primary, secondary and tertiary ranks actions, and surface container tones build
depth ([Color roles](https://m3.material.io/styles/color/roles)).

### Roles and what they are for

| Role group                                            | Use it for                                                                                          | Pair text and icons with               |
| ----------------------------------------------------- | --------------------------------------------------------------------------------------------------- | -------------------------------------- |
| `primary` / `primaryContainer`                        | The most important action on screen: FAB, high-emphasis button, active state                        | `onPrimary` / `onPrimaryContainer`     |
| `secondary` / `secondaryContainer`                    | Less urgent elements: tonal buttons, selected navigation item, filter chips                         | `onSecondary` / `onSecondaryContainer` |
| `tertiary` / `tertiaryContainer`                      | Contrasting accents that need attention but not immediately: badges, highlights, an input to notice | `onTertiary` / `onTertiaryContainer`   |
| `error` / `errorContainer`                            | Error states only; static even under dynamic color                                                  | `onError` / `onErrorContainer`         |
| `surface`                                             | Screen background                                                                                   | `onSurface`, `onSurfaceVariant`        |
| `surfaceContainerLowest` to `surfaceContainerHighest` | Cards, sheets, dialogs, navigation areas; five steps of emphasis for nesting                        | `onSurface`, `onSurfaceVariant`        |
| `outline`                                             | Important boundaries, such as a text field border                                                   | n/a                                    |
| `outlineVariant`                                      | Dividers and decorative borders only                                                                | n/a                                    |
| `inverseSurface`, `inversePrimary`                    | Snackbars and other elements that must contrast with the UI around them                             | `inverseOnSurface`                     |

### Rules that keep color accessible

- **Pair roles as designed.** `primary` with `onPrimary`, `secondaryContainer` with
  `onSecondaryContainer`. Mixed pairs (text in `onSurface` on `primaryContainer`) break when the
  user raises contrast or the wallpaper changes the scheme.
- **Containers are fills.** Never use a `*Container` role for text or icons.
- **Outline vs outline variant.** Use `outline` (or any color with 3:1 against the surface) for the
  boundary of a target; `outlineVariant` only for dividers and decoration.
- **Keep region mapping stable across sizes.** Body on `surface`, navigation on `surfaceContainer`,
  on phone and tablet alike.
- **Fixed roles** (`primaryFixed`, `primaryFixedDim` and the rest) keep the same tone in light and
  dark. Most apps never need them.

### What changes with Expressive

- `expressiveLightColorScheme()` is the default light scheme for `MaterialExpressiveTheme`; for dark
  mode the reference says to use `darkColorScheme()`
  ([API reference](https://developer.android.com/reference/kotlin/androidx/compose/material3/package-summary)).
  Dynamic color (`dynamicLightColorScheme` / `dynamicDarkColorScheme`, API 31+) still takes priority
  when you support it.
- Components gained **vibrant** color sets for emphasis:
  `IconButtonDefaults.iconButtonVibrantColors()`, `outlinedIconButtonVibrantColors()`,
  `FloatingToolbarDefaults.vibrantFloatingToolbarColors()` (vs `standardFloatingToolbarColors()`),
  and `SplitButtonDefaults`/`ToggleButtonDefaults` color sets.
- Use a second accent deliberately: the usability guide puts the main action on `primary`, selected
  settings on `secondary`, and progress highlights on `secondaryContainer`, so actions and data read
  differently.
- Use the five surface container steps to separate groups instead of borders and dividers: a grouped
  list on `surfaceContainer` over a `surface` background reads as one block.

## Typography and emphasized styles

M3 has one type scale with **two sets of 15 styles**: baseline and emphasized. Both run from Display
Large to Label Small. Emphasized styles came with the Expressive update: higher weight and small
adjustments. They are meant to be used _together_ with baseline, not instead of it.

**Where emphasized styles fit** (m3.material.io, Type scale & tokens):

- Selection and state: a selected list item, a selected menu item, an unread message, an active
  call.
- Actions: buttons for primary actions, Extended FAB, badges.
- Headlines and editorial moments (hero text).
- Text that already uses weight (medium, bold) to show hierarchy.

**Material components do not use emphasized styles by default.** You opt in per place by swapping
the baseline token for the emphasized one of the same role (for example `displayLarge` to
`displayLargeEmphasized`).

**Typeface rules**

- Brand typeface for large styles (Display, Headline), plain typeface for small ones (Body, Label).
  Roboto is the default for both; a variable font like Roboto Flex or Google Sans Flex adds more
  room for expression.
- Customize line height and letter spacing, not size. Changing sizes affects how components render
  and reflow.
- Keep emphasized styles consistent with each other (for example all heavier and all wider than
  baseline).
- Heavier weights may need wider letter spacing.
- Default to the medium language-height category and switch by detected language; fixed-height
  components are built for small (Latin) values. Ignoring this breaks layouts in Thai, Hindi,
  Burmese and others.
- Most products need only a handful of the 15 sizes. Keep clear contrast between the sizes you pick;
  avoid near-identical steps.

**Compose**

`Typography` in material3 1.5.0 exposes all 30 styles: `displayLarge` … `labelSmall` and
`displayLargeEmphasized` … `labelSmallEmphasized`. A `Typography(defaultFontFamily = …)` overload
sets one family for every style. Release 1.6.0-alpha02 fixed letter spacing on several baseline and
emphasized styles, so do not hand-copy token values from older versions.

```kotlin
// Selected state uses the emphasized style of the same role
Text(
    text = item.title,
    style = if (selected) MaterialTheme.typography.titleMediumEmphasized
            else MaterialTheme.typography.titleMedium,
)
```

**Watch for:** using emphasized on every text (it stops meaning anything), mixing bold `fontWeight`
overrides with emphasized styles, hard-coding `sp` sizes instead of styles, and animating letter
spacing during shape morphs (the usability guide says not to animate text spacing).

## Shape: corner scale, shape library and morphing

Shape is a **scale of corner styles**, not pixel values. Components map to a style; the theme
decides each style's size. The Expressive update (May 2025) added three steps, made `full` a real
token (it used to be 50% of the component size), added 35 abstract shapes and built-in shape
morphing.

| Style                       | dp            | Compose `MaterialTheme.shapes.`           |
| --------------------------- | ------------- | ----------------------------------------- |
| None                        | 0             | `none` (1.6.0-alpha02) / `RectangleShape` |
| Extra small                 | 4             | `extraSmall`                              |
| Small                       | 8             | `small`                                   |
| Medium                      | 12            | `medium`                                  |
| Large                       | 16            | `large`                                   |
| Large increased (new)       | 20            | `largeIncreased`                          |
| Extra large                 | 28            | `extraLarge`                              |
| Extra large increased (new) | 32            | `extraLargeIncreased`                     |
| Extra extra large (new)     | 48            | `extraExtraLarge`                         |
| Full                        | pill / circle | `full` (1.6.0-alpha02) / `CircleShape`    |

By default buttons, icon buttons, badges, switches, sliders and search bars use `full`; bottom app
bars and full-screen search use `none` (Compose `Shapes` reference).

**Principles (m3.material.io, Shape overview)**

- Use shapes and type in harmony; round shapes echo the roundness of Google Sans Flex.
- **Morph to connect function and feeling**: interaction states (a button being selected), actions
  in progress (loading, someone typing), environment changes (sound, temperature, time).
- **Tension is allowed**: square next to round draws attention and shows state.
- **Shape is versatile, not semantic**: never give one shape a fixed meaning.
- **Use abstract shapes sparingly**: shapes without a clear reason add clutter. Text-heavy
  containers stay rectangular.
- Decorative places (photo crops, avatar masks, empty states, illustrations) are where shape can be
  most creative.
- Asymmetric "inner corners" belong to closely grouped items: connected button groups, split
  buttons, segmented lists and menus. The components do this for you.

**Morphing in Compose**

- Built in: `Button(shapes = ButtonDefaults.shapes())` morphs to `pressedShape` on press;
  `ToggleButton` morphs between round and square on check; `IconButton(shapes =
  IconButtonDefaults.shapes())` and `toggleableShapes()`; `ButtonGroup` items widen on press
  (`animateWidth`); `LoadingIndicator` cycles through MaterialShapes.
- Library: `MaterialShapes.Cookie9Sided` and 34 others are `RoundedPolygon`s from
  `androidx.graphics:graphics-shapes`. `RoundedPolygon.toShape()` gives a Compose `Shape`
  (remembered) and `Morph.toPath(progress)` gives a `Path`. **Both are still
  `@ExperimentalMaterial3ExpressiveApi` in 1.5.0.**
- Shape morphing uses the expressive motion scheme by default; switch to standard where needed.

```kotlin
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Avatar(painter: Painter) {
    Image(
        painter = painter,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(56.dp).clip(MaterialShapes.Cookie9Sided.toShape()),
    )
}
```

**Nesting:** inner radius = outer radius minus padding. Never repeat the outer radius inside a
container (a common reason screens look "off").

## Motion: the spring motion scheme

M3 Expressive introduced the **motion physics system** (May 2025). It replaces the older
easing-and-duration system. Every animation is a **spring** (stiffness, damping, initial velocity)
taken from a **motion scheme**.

**Two schemes**

- **Expressive**: Material's opinionated default. Overshoots and bounces. Use it for most products,
  and always for hero moments and key interactions.
- **Standard**: minimal bounce, more functional. For utilitarian products.
- Pick one at the theme. Swap per element only to emphasize a moment. A custom scheme is allowed.

**Six tokens per scheme** = 3 speeds x 2 types. The scheme is not part of the token name
(`md.sys.motion.spring.fast.spatial`), so changing the scheme changes everything at once.

| Type    | Animates                                       | Overshoot               |
| ------- | ---------------------------------------------- | ----------------------- |
| Spatial | position, size, rotation, corner radius, shape | yes, bounces into place |
| Effects | color, opacity                                 | never                   |

| Speed                 | Spatial example                             | Effects example             |
| --------------------- | ------------------------------------------- | --------------------------- |
| Fast                  | small components: switch, button            | switch handle color         |
| Default (most motion) | partial-screen: bottom sheet, expanded rail | content opacity in a rail   |
| Slow                  | full-screen                                 | full-screen content refresh |

All Material component motion runs on two tokens: expressive fast spatial and expressive fast
effects. In Compose, 21 Material components use the physics system by default. Token values differ
by device (watch, phone, tablet) so "fast" always feels fast.

Reference spring values, as listed in the earlier m3-motion skill (taken from the Compose motion
tokens; not re-checked here):

| Token                         | Expressive damping / stiffness | Standard   |
| ----------------------------- | ------------------------------ | ---------- |
| fastSpatial                   | 0.6 / 800                      | 0.9 / 1400 |
| defaultSpatial                | 0.8 / 380                      | 0.9 / 700  |
| slowSpatial                   | 0.8 / 200                      | 0.9 / 300  |
| fast / default / slow Effects | 1.0 / 3800, 1600, 800          | same       |

**Compose**

```kotlin
MaterialExpressiveTheme(
    colorScheme = colorScheme,
    motionScheme = MotionScheme.expressive(), // or MotionScheme.standard()
    content = content,
)

// Custom animation that follows the theme
val scale by animateFloatAsState(
    targetValue = if (pressed) 0.92f else 1f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
)
val container by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.surfaceContainer,
    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
)

// Swap the scheme for one subtree
MaterialTheme(motionScheme = MotionScheme.standard()) { SettingsList() }
```

- Read the scheme with `MaterialTheme.motionScheme`. `LocalMotionScheme` was deprecated and then
  removed; do not use it.
- `MotionScheme` methods: `default/fast/slow` + `SpatialSpec()` / `EffectsSpec()`, each a generic
  `FiniteAnimationSpec<T>`.
- A custom scheme implements `MotionScheme` and returns `spring(dampingRatio, stiffness)` from each
  method.
- 1.5.0 notes: sheets now respect `MaterialTheme.motionScheme` while dragging; 1.6.0-alpha01 adds
  `HorizontalSharedAxisNavigationTransitions` and `FadeThroughNavigationTransitions` for navigation.

**Rules**

- Use springs, not `tween(300)` with hand-picked easing, for anything interactive. Springs keep
  velocity when interrupted.
- Spatial springs for movement and shape, effects springs for color and alpha. A bouncing color
  looks broken.
- No bouncy springs on frequent screen-to-screen transitions; keep the bounce for components and
  hero moments (earlier m3-motion skill, from the transitions guidance).
- Respect reduced motion: when animations are off, replace movement with fades and drop decorative
  loops and morphs.

## Components and when to use each

Status is for `androidx.compose.material3` **1.5.0** (stable, Nov 18, 2026). "Exp." means
`@ExperimentalMaterial3ExpressiveApi` and needs `@OptIn`.

| Job                                  | Component                                                           | Compose API                                                                                                                         | Status                          |
| ------------------------------------ | ------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------- | ------------------------------- |
| The one main action on a screen      | FAB, sized small/medium/large; extended FAB when it needs a label   | `FloatingActionButton`, `MediumFloatingActionButton`, `LargeFloatingActionButton`, `Small/Medium/LargeExtendedFloatingActionButton` | stable                          |
| 2 to 6 related main actions          | FAB menu (replaces speed dial)                                      | `FloatingActionButtonMenu`, `ToggleFloatingActionButton`, `FloatingActionButtonMenuItem`                                            | stable                          |
| Inline action                        | Button: filled > tonal > elevated > outlined > text, sizes XS to XL | `Button(shapes = ButtonDefaults.shapes())`, `ButtonDefaults.*ContainerHeight`, `shapesFor`, `contentPaddingFor`, `textStyleFor`     | stable                          |
| On/off action                        | Toggle button (round to square morph)                               | `ToggleButton`, `ElevatedToggleButton`, `FilledTonalToggleButton`, `OutlinedToggleButton`                                           | stable                          |
| Icon-only action                     | Icon button XS to XL, narrow/default/wide, round or square          | `IconButton(shapes = IconButtonDefaults.shapes())`, `IconButtonDefaults.*ContainerSize(widthOption)`                                | stable                          |
| Related actions, or pick 1 of 2 to 5 | Button group, standard or connected (replaces segmented button)     | `ButtonGroup { clickableItem / toggleableItem / customItem }`, `ButtonGroupDefaults.connected*ButtonShapes()`                       | stable                          |
| Action plus its variants             | Split button                                                        | `SplitButtonLayout` + `SplitButtonDefaults.LeadingButton` / `TrailingButton`                                                        | stable (see note)               |
| Page actions always in view          | Docked or floating toolbar (replaces bottom app bar)                | `FlexibleBottomAppBar`, `HorizontalFloatingToolbar`, `VerticalFloatingToolbar`                                                      | stable                          |
| Title, back, 1 to 2 actions          | App bar: small, medium flexible, large flexible, search app bar     | `TopAppBar`, `MediumFlexibleTopAppBar`, `LargeFlexibleTopAppBar`, `TwoRowsTopAppBar`, `AppBarWithSearch`                            | stable; `AppBarWithSearch` exp. |
| 3 to 5 destinations, compact         | Short navigation bar (flexible)                                     | `ShortNavigationBar`, `ShortNavigationBarItem`                                                                                      | stable                          |
| Destinations, medium and larger      | Navigation rail, collapsed or expanded (replaces drawer)            | `WideNavigationRail`, `ModalWideNavigationRail`, `WideNavigationRailItem`                                                           | stable                          |
| Short indeterminate wait (under 5 s) | Loading indicator, plain or contained; pull to refresh              | `LoadingIndicator`, `ContainedLoadingIndicator`, `PullToRefreshDefaults.LoadingIndicator`                                           | **exp.**                        |
| Known progress or long wait          | Linear / circular progress, optionally wavy                         | `LinearWavyProgressIndicator`, `CircularWavyProgressIndicator`                                                                      | stable                          |
| Scannable list                       | List, standard or segmented (each item its own rounded container)   | `ListItem`, `SegmentedListItem`, `ListItemDefaults.segmentedShapes(index, count)`                                                   | stable                          |
| Menu with selection                  | Vertical menu with groups                                           | `DropdownMenuGroup`, `SelectableDropdownMenuItem`, `CheckableDropdownMenuItem`                                                      | stable                          |
| Browse images                        | Carousel                                                            | `HorizontalMultiBrowseCarousel`, `HorizontalUncontainedCarousel`, `Modifier.carouselParallaxScrollEffect` (exp.)                    | mixed                           |
| Number by scrolling                  | Scroll field, vibrant time picker                                   | `ScrollField`, `TimeScroll`, `VibrantTimePickerDialog`                                                                              | stable                          |
| Text input                           | Text field (state-based)                                            | `TextField(state = rememberTextFieldState())`; `value/onValueChange` overloads deprecated in 1.6.0-alpha01                          | stable                          |
| Abstract shape or morph              | Shape library                                                       | `MaterialShapes`, `RoundedPolygon.toShape()`, `Morph.toPath()`                                                                      | **exp.**                        |

**No longer recommended** in Expressive (keep in old screens, do not add new): segmented button,
bottom app bar, baseline navigation bar, navigation drawer, medium and large (non-flexible) top app
bars, assist and suggestion chips (move to buttons), indeterminate `CircularProgressIndicator` for
short waits.

**Note on split button:** the current API reference documents `SplitButtonLayout`, but a 1.5.0
release note says a `SplitButton` composable replaces it. Check the version you build against before
writing code.

**How to choose emphasis on a screen** (usability guide): the main action is the largest, sits low
on the screen within thumb reach, and uses the primary color; supporting actions use secondary or
tonal colors; everything else stays calm. One or two hero moments per product, not per screen.

## Layout and adaptive

- **Containment is one of the seven tactics.** Group related things in visible containers (surface
  container roles, segmented lists, cards) instead of floating text separated by dividers. Calm,
  uniform layouts for content; save variety for the one area that matters.
- **Window size classes drive navigation.** Compact: short navigation bar at the bottom. Medium and
  larger: navigation rail, collapsed or expanded (`WideNavigationRail`); modal rail
  (`ModalWideNavigationRail`) instead of a modal drawer. `NavigationSuiteScaffold` (artifact
  `material3-adaptive-navigation-suite`) switches between them for you.
- **Keep color and placement stable across breakpoints**: the same region keeps the same color role
  when the layout changes (color roles guidance).
- **Floating toolbars** sit above content near the bottom edge
  (`FloatingToolbarDefaults.ScreenOffset`) and hide on scroll with
  `exitAlwaysScrollBehavior(exitDirection = Bottom)` plus `Modifier.nestedScroll`. Use a vertical
  floating toolbar on wide screens.
- **Flexible app bars** (`MediumFlexibleTopAppBar`, `LargeFlexibleTopAppBar`) collapse on scroll
  with `TopAppBarDefaults.exitUntilCollapsedScrollBehavior()`; they support a subtitle and centered
  title.
- **Main action low on the screen.** The usability guide puts the primary action in reach of the
  thumb, as an extra-large button, FAB or toolbar action.
- **Edge to edge.** Draw behind system bars and handle insets through `Scaffold` padding or
  `WindowInsets`; required when targeting SDK 35+.
- **Canonical layouts** for medium and larger windows: list-detail, supporting pane, feed
  (`material3-adaptive` artifacts). Inferred: the Expressive guidance does not change these; it
  changes the components inside them.
- **Language height.** Leave vertical room for taller scripts; fixed-height rows built for Latin
  text clip Thai, Hindi or Burmese.

## Accessibility and contrast

Expressive is meant to make UI _easier_ to use (key elements found up to 4x faster in Google's
studies), so accessibility checks are part of the design, not an afterthought.

- **Contrast**: use the color role pairs as designed (`onPrimary` on `primary`, `onSurfaceVariant`
  on `surfaceContainer*`). Text 4.5:1 (3:1 for large text); icons and meaningful component
  boundaries 3:1. Containers are fills, never text colors.
- **Contrast levels**: the scheme supports standard, medium and high contrast; test with the system
  high-contrast setting. 1.5.0 fixed navigation item label colors under high contrast.
- **Touch targets**: at least 48 x 48 dp. The XS button and XS icon button are visually smaller;
  keep `minimumInteractiveComponentSize()` or the default padding so the touch area stays 48 dp.
- **Icon-only actions** need a `contentDescription` and a tooltip (`TooltipBox` + `PlainTooltip`).
  The research found that removing text labels from an email app's actions hurt usability: keep
  labels where people need them.
- **State is not color alone**: toggle buttons and selected list items also change shape and use
  emphasized type; still expose state with `Modifier.semantics { stateDescription = ... }` or the
  `selectable`/`toggleable` roles. Connected button groups used for single choice need
  `Role.RadioButton`.
- **Focus**: the `material3-ripple` artifact draws inset focus rings; check that keyboard and D-pad
  focus is visible on every custom component.
- **Motion**: honor "Remove animations". Replace morphs, bounces and loops with fades.
- **Text scaling**: test at 200% font size. Never hard-code heights that clip text; emphasized
  styles are heavier and slightly wider.
- **Loading**: `LoadingIndicator` and wavy progress need a `contentDescription` or a semantics label
  that says what is loading.

## Compose setup, versions and code

**Versions (as of Dec 16, 2026)**

- `androidx.compose.material3:material3:1.5.0` is the current stable (released Nov 18, 2026). Most
  Expressive APIs are stable here.
- 1.6.0-alpha02 (Dec 2, 2026) adds `Shapes.full` / `none` fixes and letter-spacing fixes;
  1.6.0-alpha01 deprecates `TextField(value, onValueChange)` in favor of `TextFieldState`.
- **Do not use 1.4.0 for Expressive**: it removed all `@ExperimentalMaterial3ExpressiveApi` APIs;
  they returned in 1.5.0.
- Still experimental in 1.5.0: `LoadingIndicator`, `ContainedLoadingIndicator`,
  `PullToRefreshDefaults.LoadingIndicator`, `MaterialShapes` with `toShape()` / `toPath()`,
  `AppBarWithSearch`, `Modifier.carouselParallaxScrollEffect`, the standalone `BottomSheet`.
- Compose Material 2 (`androidx.compose.material`) is being deprecated. No M2 imports in an
  Expressive app.

```kotlin
// build.gradle.kts
dependencies {
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.compose.material3:material3-adaptive-navigation-suite:1.5.0")
}
```

**Theme**

```kotlin
@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme()          // or your Theme Builder dark scheme
        else -> expressiveLightColorScheme()    // Expressive light baseline
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(), // pass it explicitly
        shapes = Shapes(),
        typography = Typography(),
        content = content,
    )
}
```

All four parameters of `MaterialExpressiveTheme` are nullable; the reference does not state which
motion scheme it uses when you pass none (inferred: expressive), so pass it explicitly.

**Buttons that morph on press**

```kotlin
Button(onClick = onSave, shapes = ButtonDefaults.shapes()) { Text("Save") }

// Larger, size-aware button
val height = ButtonDefaults.MediumContainerHeight
Button(
    onClick = onPlay,
    modifier = Modifier.heightIn(height),
    contentPadding = ButtonDefaults.contentPaddingFor(height),
    shapes = ButtonDefaults.shapesFor(height),
) {
    Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
    Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(height)))
    Text("Play", style = ButtonDefaults.textStyleFor(height))
}
```

**Connected button group (single choice)**

```kotlin
val options = listOf("Day", "Week", "Month")
var selected by rememberSaveable { mutableIntStateOf(0) }
Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
    options.forEachIndexed { index, label ->
        ToggleButton(
            checked = selected == index,
            onCheckedChange = { selected = index },
            shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            },
            modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
        ) { Text(label) }
    }
}
```

**Standard button group with overflow**

```kotlin
ButtonGroup(overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) }) {
    clickableItem(onClick = onCopy, label = "Copy")
    clickableItem(onClick = onShare, label = "Share")
    clickableItem(onClick = onDelete, label = "Delete")
}
```

**Floating toolbar that collapses on scroll** (pattern from the official sample)

```kotlin
var expanded by rememberSaveable { mutableStateOf(true) }
Scaffold { innerPadding ->
    Box(Modifier.padding(innerPadding)) {
        HorizontalFloatingToolbar(
            expanded = expanded,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = -FloatingToolbarDefaults.ScreenOffset)
                .zIndex(1f),
        ) {
            IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, contentDescription = "Search") }
            IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "New") }
        }
        LazyColumn(
            modifier = Modifier.floatingToolbarVerticalNestedScroll(
                expanded = expanded,
                onExpand = { expanded = true },
                onCollapse = { expanded = false },
            ),
        ) { /* items */ }
    }
}
```

**FAB menu** (shortened from the official sample; keep its tooltip and accessibility actions in real
code)

```kotlin
var menuOpen by rememberSaveable { mutableStateOf(false) }
BackHandler(menuOpen) { menuOpen = false }
FloatingActionButtonMenu(
    expanded = menuOpen,
    button = {
        ToggleFloatingActionButton(
            checked = menuOpen,
            onCheckedChange = { menuOpen = !menuOpen },
            modifier = Modifier.semantics {
                stateDescription = if (menuOpen) "Expanded" else "Collapsed"
                contentDescription = "Toggle menu"
            },
        ) {
            val icon by remember { derivedStateOf { if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.Add } }
            Icon(rememberVectorPainter(icon), contentDescription = null, modifier = Modifier.animateIcon({ checkedProgress }))
        }
    },
) {
    FloatingActionButtonMenuItem(
        onClick = { menuOpen = false; onNewChat() },
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        text = { Text("New chat") },
    )
}
```

**Segmented list**

```kotlin
Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
    items.forEachIndexed { index, item ->
        SegmentedListItem(
            onClick = { onOpen(item) },
            shapes = ListItemDefaults.segmentedShapes(index = index, count = items.size),
            leadingContent = { Icon(item.icon, contentDescription = null) },
            supportingContent = { Text(item.subtitle) },
        ) { Text(item.title) }
    }
}
```

**Loading (experimental)**

```kotlin
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Loading() {
    ContainedLoadingIndicator(Modifier.semantics { contentDescription = "Loading messages" })
}

// Known progress: wavy indicator (stable)
LinearWavyProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
```

The snippets follow the signatures in the developer.android.com reference for 1.5.0; they were not
compiled in this session. Imports are left out for length.

## Common mistakes that look M2-ish or broken

**Looks like Material 2 or plain M3**

- `MaterialTheme` with no motion scheme, so components never bounce or morph. Use
  `MaterialExpressiveTheme` and `MotionScheme.expressive()`.
- Every corner the same small radius (4 to 8 dp), or hard-coded `RoundedCornerShape(12.dp)`
  everywhere. Use the theme scale; buttons and icon buttons are fully round by default.
- Buttons with the old shape API: `Button(onClick, shape = …)` instead of `shapes =
  ButtonDefaults.shapes()`, so nothing morphs on press.
- Lists as plain rows separated by `HorizontalDivider`. Expressive uses containment: segmented list
  items on `surfaceContainer*` with a small gap.
- Bottom app bar, segmented buttons, navigation drawer, baseline `NavigationBar`, medium/large
  (non-flexible) top app bars in new screens.
- `CircularProgressIndicator()` spinner for a short wait. Use `LoadingIndicator` (or a wavy
  indicator for real progress).
- Elevation shadows to separate surfaces. M3 uses tonal surface container roles.
- Tiny 24 dp icon buttons crowded in the top app bar, and the main action hidden there instead of
  low on the screen.
- Every text in the same weight; no emphasized styles anywhere.

**Looks broken or overdone**

- Too much expression: abstract shapes on text containers, several hero moments on one screen, every
  element a different color. The research found that redesigns without enough structure lowered
  usability.
- Equal-prominence elements crowded together, so nothing reads as the main action (usability guide).
- Container colors used as text colors, or `onPrimary` text on a container, giving low contrast.
- Hard-coded hex colors that ignore dark theme, dynamic color and high contrast.
- `tween` animations with custom easing next to spring-driven components: the app moves two
  different ways.
- Effects (color, alpha) animated with a spatial spring, so colors overshoot and flash.
- Letter spacing or text size animated during a morph; text should stay stable.
- Nested rounded containers repeating the outer radius, so the inner corners look fat.
- Removing text labels from actions to look cleaner (the email-app study showed this hurts).
- Fixed-height rows that clip text at large font sizes or in taller scripts.
- Experimental APIs used without `@OptIn`, or Expressive code on 1.4.0 where those APIs were
  removed.

## Screen review checklist

Run this on each screen (screenshots in light, dark, and at 200% font size).

**Hierarchy**

- [ ] One main action, clearly the most prominent: largest, low on the screen, primary color.
- [ ] Supporting actions use secondary/tonal; the rest is calm.
- [ ] At most one hero moment on the screen (one or two in the whole product).
- [ ] Related content is contained (cards, segmented lists, surface containers), not just divided.

**Theme**

- [ ] `MaterialExpressiveTheme` with an explicit `MotionScheme`.
- [ ] No hex colors, `sp` sizes or `RoundedCornerShape(n.dp)` literals in screen code.
- [ ] Color roles used in their pairs; containers are never text colors.
- [ ] Emphasized type on selected, active and unread items and on the main action.

**Components**

- [ ] No new uses of components Expressive no longer recommends.
- [ ] Buttons and icon buttons use `shapes =` so they morph.
- [ ] Short waits use `LoadingIndicator`; real progress uses a progress indicator.
- [ ] Navigation matches the window size (short nav bar on compact, rail on medium+).

**Motion**

- [ ] Custom animations take specs from `MaterialTheme.motionScheme`.
- [ ] Spatial specs for movement and shape, effects specs for color and alpha.
- [ ] Works with animations turned off.

**Accessibility**

- [ ] Text 4.5:1, icons and boundaries 3:1, also in dark and high contrast.
- [ ] Touch targets 48 dp, including XS buttons.
- [ ] Icon-only actions have `contentDescription` and a tooltip.
- [ ] Selection and toggle state exposed to TalkBack, not only through shape or color.
- [ ] Visible focus for keyboard and D-pad.

**Build**

- [ ] `material3` 1.5.0 or newer; every experimental API has
      `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`.
- [ ] No `androidx.compose.material` (M2) imports.

## Sources

Read for this reference on Dec 16, 2026:

- [Expressive design: Google's UX research](https://design.google/library/expressive-material-design-google-research)
  (Google Design)
- [Material Design 3 home](https://m3.material.io/) and the M3 Expressive blog posts on
  m3.material.io
- [Color roles](https://m3.material.io/styles/color/roles)
- [Typography: type scale & tokens](https://m3.material.io/styles/typography/type-scale-tokens)
- [Shape: overview & principles](https://m3.material.io/styles/shape/overview-principles),
  [corner radius scale](https://m3.material.io/styles/shape/corner-radius-scale),
  [shape morph](https://m3.material.io/styles/shape/shape-morph)
- [Motion physics system](https://m3.material.io/styles/motion/overview/how-it-works)
- [Compose Material 3 release notes](https://developer.android.com/jetpack/androidx/releases/compose-material3)
- [androidx.compose.material3 API reference](https://developer.android.com/reference/kotlin/androidx/compose/material3/package-summary),
  including `MaterialExpressiveTheme`, `MotionScheme`, `Typography`, `Shapes`, `MaterialShapes`,
  `ButtonDefaults`, `ButtonGroup`, `SplitButtonLayout`, `FloatingActionButtonMenu`,
  `HorizontalFloatingToolbar`, `LoadingIndicator`, `SegmentedListItem`, `ShortNavigationBar`,
  `WideNavigationRail`

Also reused: the 12 `m3-*` skills written on Dec 12, 2026 in the `8-six/agents` repository (branch
`claude/pensive-edison-ejynt4`, not merged). Spring values and the "no longer recommended" list come
from there and were not re-checked against the site.
