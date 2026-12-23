# Motion physics (springs)

Contents: [Two systems](#two-systems) · [Schemes](#schemes) · [Picking a spec](#picking-a-spec) · [Setting the scheme](#setting-the-scheme) · [Using specs in your own animations](#using-specs-in-your-own-animations) · [Custom scheme](#custom-scheme) · [Interruptions and gestures](#interruptions-and-gestures) · [Reduced motion](#reduced-motion) · [Web and other platforms](#web-and-other-platforms)

## Two systems

| System | Used for | Where |
| --- | --- | --- |
| Motion physics (springs: damping + stiffness) | Component motion: press, toggle, expand, move, resize, shape morph | `MaterialTheme.motionScheme` |
| Easing and duration (legacy) | Screen transitions, as documented by m3.material.io today. The site says they will move to physics later | `tween(...)`, see [transitions.md](transitions.md) |

A spring has no fixed duration. It starts from the current value **and current velocity**, so it can be interrupted and retargeted without a jump. A `tween` restarts its curve and looks broken when the user taps again halfway.

## Schemes

Two presets. A scheme is six specs: {fast, default, slow} × {spatial, effects}.

`(dampingRatio, stiffness)`, as in androidx-main `ExpressiveMotionTokens.kt` / `StandardMotionTokens.kt`:

| Spec | `expressive()` | `standard()` |
| --- | --- | --- |
| fastSpatial | 0.6, 800 | 0.9, 1400 |
| defaultSpatial | 0.8, 380 | 0.9, 700 |
| slowSpatial | 0.8, 200 | 0.9, 300 |
| fastEffects | 1.0, 3800 | 1.0, 3800 |
| defaultEffects | 1.0, 1600 | 1.0, 1600 |
| slowEffects | 1.0, 800 | 1.0, 800 |

- Damping below 1 overshoots. Expressive spatial springs bounce visibly; standard ones barely do.
- Effects springs are identical in both schemes and never bounce (damping 1.0).

**Which scheme**
- `expressive()`: Google's default recommendation. Hero moments, consumer screens, playful brands, low-frequency actions.
- `standard()`: dense, utilitarian, frequently repeated screens. The right base for the [compact style](compact-thin.md).

`MaterialTheme` alone defaults to `standard()`. `MaterialExpressiveTheme` falls back to `expressive()` when no `motionScheme` is given and no outer theme set one.

## Picking a spec

Ask two questions.

**1. What changes?**
- Position, size, bounds, rotation, corner radius, shape → **spatial** (may overshoot).
- Color, alpha, elevation tint → **effects** (must not overshoot).

**2. How much of the screen moves?**

| Speed | Use for | Examples |
| --- | --- | --- |
| fast | Small components | switch handle, button press morph, icon rotation, checkbox, chip selection |
| default | Partially covers the screen | bottom sheet, expanding card, navigation rail expanding, FAB menu |
| slow | Full screen | full-screen content refresh, full-screen takeover |

One element often needs both: a card that grows and changes color uses `defaultSpatialSpec()` for size and `defaultEffectsSpec()` for color.

Components you get from the library already do this (the m3 "how it works" page says component motion runs on the expressive fast spatial and fast effects tokens in its example). Do not override them.

## Setting the scheme

App-wide:

```kotlin
MaterialExpressiveTheme(
    colorScheme = colorScheme,
    motionScheme = MotionScheme.expressive(), // or standard()
) { AppNavHost() }
```

One subtree (a dense list inside an expressive app, or a hero inside a calm app):

```kotlin
MaterialTheme(motionScheme = MotionScheme.standard()) {
    SettingsList()
}
```

`LocalMotionScheme` is deprecated in 1.5.0. Read `MaterialTheme.motionScheme` and override by nesting `MaterialTheme`.

## Using specs in your own animations

Never hard-code `tween(1000)` or `spring()` numbers in app code. Read the scheme.

```kotlin
val motion = MaterialTheme.motionScheme

val scale by animateFloatAsState(
    targetValue = if (selected) 1.15f else 1f,
    animationSpec = motion.fastSpatialSpec(),
    label = "scale",
)
val tint by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant,
    animationSpec = motion.fastEffectsSpec(),
    label = "tint",
)

Icon(
    imageVector = icon,
    contentDescription = label,
    tint = tint,
    modifier = Modifier.graphicsLayer {   // lambda form: no recomposition per frame
        scaleX = scale
        scaleY = scale
    },
)
```

Rules:
- `MaterialTheme.motionScheme` is a composable read. Capture the scheme or the spec in composition, then use it inside non-composable lambdas (`transitionSpec`, `boundsTransform`, `LaunchedEffect`).
- Specs are generic: `motion.defaultSpatialSpec<IntOffset>()`, `<IntSize>`, `<Rect>`, `<Dp>`.
- Animate in the draw or layout phase (`graphicsLayer {}`, `offset {}`, `drawBehind {}`) instead of recomposing.
- Text that scales needs `style = LocalTextStyle.current.copy(textMotion = TextMotion.Animated)`.
- A bouncing alpha or color is a bug: it was given a spatial spec.

Several properties driven by one state:

```kotlin
val transition = updateTransition(expanded, label = "card")
val corner by transition.animateDp(
    transitionSpec = { motion.defaultSpatialSpec() }, label = "corner",
) { if (it) 28.dp else 12.dp }
val container by transition.animateColor(
    transitionSpec = { motion.defaultEffectsSpec() }, label = "container",
) { if (it) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainer }
```

`animateColor`'s target lambda is composable, so theme colors can be read there.

## Custom scheme

Only when brand motion really differs. Implement the six functions.

```kotlin
object PlayfulMotion : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = spring(0.6f, 700f)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = spring(0.6f, 1400f)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = spring(0.6f, 300f)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = spring(1f, 1600f)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = spring(1f, 3800f)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = spring(1f, 800f)
}
```

Keep effects damping at 1. Very high stiffness reads as a jump cut; very low feels sluggish.

## Interruptions and gestures

- `animate*AsState`, `Animatable.animateTo` and `updateTransition` retarget from the current value and velocity. Nothing extra to do.
- After a drag or fling, pass the gesture velocity to the spring:

```kotlin
val offset = remember { Animatable(0f) }
val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
val scope = rememberCoroutineScope()

Modifier
    .offset { IntOffset(offset.value.roundToInt(), 0) }
    .draggable(
        orientation = Orientation.Horizontal,
        state = rememberDraggableState { delta -> scope.launch { offset.snapTo(offset.value + delta) } },
        onDragStopped = { velocity -> offset.animateTo(0f, spec, initialVelocity = velocity) },
    )
```

- Never block input while an animation runs.

## Reduced motion

- Compose animations follow the system animator duration scale, so "Remove animations" ends them immediately. Make sure the end state is complete and usable without the motion.
- m3 guidance when motion is reduced: use subtle fades instead of large slides or scales, and turn off decorative effects such as parallax and shape morphing.
- Hand-written frame loops (`withFrameNanos`) do not follow the scale by themselves. Check `coroutineContext[MotionDurationScale]?.scaleFactor` and skip the loop when it is 0.

## Web and other platforms

For CSS or other places without springs, m3 gives bezier approximations:

| Spec | cubic-bezier | ms |
| --- | --- | --- |
| expressive fast spatial | 0.42, 1.67, 0.21, 0.90 | 350 |
| expressive default spatial | 0.38, 1.21, 0.22, 1.00 | 500 |
| expressive slow spatial | 0.39, 1.29, 0.35, 0.98 | 650 |
| standard fast/default/slow spatial | 0.27, 1.06, 0.18, 1.00 | 350 / 500 / 750 |
| fast effects (both) | 0.31, 0.94, 0.34, 1.00 | 150 |
| default effects (both) | 0.34, 0.80, 0.34, 1.00 | 200 |
| slow effects (both) | 0.34, 0.88, 0.34, 1.00 | 300 |

Token names look like `md.sys.motion.spring.fast.spatial`; the scheme is not part of the name, so swapping schemes changes values without renaming.

Sources: https://m3.material.io/blog/m3-expressive-motion-theming · https://m3.material.io/styles/motion/overview/how-it-works · androidx `ExpressiveMotionTokens.kt`, `StandardMotionTokens.kt`, `MotionScheme.kt`.
