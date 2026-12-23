# Setup, versions and migration

Checked December 23, 2026. Re-check the [release notes](https://developer.android.com/jetpack/androidx/releases/compose-material3).

| Artifact | Version | Note |
| --- | --- | --- |
| material3 | 1.5.0 stable (November 18, 2026) | expressive theming and most expressive components stable |
| material3 | 1.6.0-alpha03 (December 16, 2026) | navigation transition presets and more; alpha |

Do not use 1.4.0 for Expressive, and do not mix in Material 2.

```kotlin
dependencies {
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.compose.material3:material3-adaptive-navigation-suite:1.5.0")
    implementation("androidx.compose.material3.adaptive:adaptive-layout:<latest stable>")
    implementation("androidx.compose.material3.adaptive:adaptive-navigation:<latest stable>")
}
```

## Theme

```kotlin
@Composable
fun AppTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> expressiveLightColorScheme()
    }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
```

## Still experimental in 1.5.0

- `LoadingIndicator`, `ContainedLoadingIndicator`, `PullToRefreshDefaults.LoadingIndicator`
- `MaterialShapes` and `toShape` / `toPath`
- `AppBarWithSearch`
- `Modifier.carouselParallaxScrollEffect` (stable in 1.6.0-alpha03 with API changes)
- the standalone static `BottomSheet`

Some stable-looking APIs still need `ExperimentalMaterial3Api` (for example `rememberBottomSheetState`). Let the compiler tell you and opt in at the smallest scope.

## Changes in 1.5.0 that break or surprise

- `Slider` / `RangeSlider` are state based (`SliderState`); `onValueChange` is required; old stateless forms deprecated.
- `SecureTextField` defaults to system obfuscation.
- `ModalBottomSheet` and `BottomSheetScaffold` no longer remove `PartiallyExpanded` by themselves.
- Sheets follow the theme's `motionScheme`.
- `LocalMotionScheme` deprecated.

## 1.6.0 alpha highlights

- `HorizontalSharedAxisNavigationTransitions`, `FadeThroughNavigationTransitions` (with predictive back).
- `TextField` value/`onValueChange` overloads and `DecorationBox` deprecated.
- `Typography()` emphasized styles use the emphasized type scale.
- `Shapes` gains `full` and `none`; switch drag fixes; list item performance.
