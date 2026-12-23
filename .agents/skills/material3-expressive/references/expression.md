# Expressive tactics: shape, color, type, emphasis

Google's research (46 studies, 18,000+ participants, per the m3 blog) reports that expressive screens were preferred by all ages and key elements were found up to 4 times faster. The gain comes from hierarchy, not from making everything big.

Contents: [Seven tactics](#seven-tactics) · [Hero moments](#hero-moments) · [Shape](#shape) · [Color](#color) · [Type](#type)

## Seven tactics

| Tactic | Do | Watch out |
| --- | --- | --- |
| Variety of shapes | Break from the surrounding shape style to mark one thing | A small shape makes an essential action look less important |
| Rich color and surfaces | Use primary, secondary, tertiary and surface tones to rank | Without contrast, elements blend together |
| Type emphasis | Emphasized styles for headlines and selected states | Emphasis everywhere is no emphasis |
| Contain content | Group related items on surfaces | Ungrouped content reads as noise |
| Fluid motion | Shape morph, springs, surface effects | See [motion.md](motion.md) |
| Component flexibility | Adapt size and layout of components to the window | |
| Hero moments | One or two per product | |

## Hero moments

A hero moment is a short, emotionally important interaction. Before adding one ask: is it emotionally impactful, and is it a key interaction? At most 1 or 2 per product. Never on settings, forms or error states.

## Shape

- Scale (dp): extraSmall 4, small 8, medium 12, large 16, largeIncreased 20, extraLarge 28, extraLargeIncreased 32, extraExtraLarge 48, full.
- Read `MaterialTheme.shapes.*`; no literal radii in screens.
- Never give a shape a fixed meaning. Never put text in a decorative polygon.
- Nested corners: inner radius = outer radius − padding.
- `MaterialShapes` (the decorative polygons) is experimental in 1.5.0; use for avatars, loaders and hero art, not for text containers. `Modifier.clip(MaterialShapes.Cookie9Sided.toShape())`
- Morph on press or selection, not continuously.

## Color

- `expressiveLightColorScheme()` for light; `darkColorScheme()` or dynamic color for dark.
- Pair `x` with `onX`; containers are fills, never text colors.
- Surfaces use `surfaceContainerLowest … Highest`, not shadows. A region keeps its role across breakpoints and states.
- No color literals in screens; test dark, dynamic and high contrast.
- Contrast 4.5:1 for text, 3:1 for large text and UI parts.

## Type

| Token | Size / line (sp) |
| --- | --- |
| labelSmall | 11 / 16 |
| labelMedium | 12 / 16 |
| labelLarge | 14 / 20 |
| bodyMedium | 14 |
| bodyLarge | 16 |
| titleSmall | 14 |
| titleMedium | 16 |
| titleLarge | 22 |

`MaterialTheme.typography.titleLargeEmphasized` and friends mark selected, active and headline text. From 1.6.0-alpha03 `Typography()` builds emphasized styles from the emphasized scale; before that they copied the baseline.

Customize line height and tracking rather than sizes, and leave room for taller scripts.

## Emphasis per screen

1. One main action, low on the screen, primary color.
2. Supporting actions tonal or lower.
3. Secondary screens use fewer tactics than entry screens.
4. Keep text labels; an icon alone is rarely enough for a new action.

Sources: https://m3.material.io/blog/building-with-m3-expressive · androidx `ShapeTokens.kt`, `TypeScaleTokens.kt`.
