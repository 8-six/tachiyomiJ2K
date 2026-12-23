# Accessibility and screen review

## Accessibility

- Touch targets ≥ 48 dp, also in compact style.
- Contrast 4.5:1 for text, 3:1 for large text and UI parts. Check text over images with the scrim in place.
- Every icon-only control has a `contentDescription` and a tooltip; decorative icons pass `null`.
- Connected single-select buttons use `Role.RadioButton`; expandable controls set `stateDescription`; section labels use `heading()`.
- Rows with a `Switch` are toggleable as a whole (`checked` overload, `Switch(onCheckedChange = null)`).
- Text scales to 200% without clipping: minimum heights, not fixed heights.
- Works with "Remove animations": nothing depends on seeing motion.
- Focus order is sensible and focus returns to the trigger when a menu or sheet closes.
- Gesture actions (swipe, pull, drag) have a button alternative.

## Review checklist

1. material3 1.5.0+, no Material 2 imports.
2. One main action per screen; hero moments ≤ 2 in the product.
3. Expressive component used where one exists, and buttons pass `shapes =` (see [components.md](components.md#choose-by-job)).
4. No color, size or radius literals outside theme, spacing object and image scrims.
5. Motion comes from `motionScheme`; spatial specs for bounds and shape, effects specs for color and alpha.
6. Transition pattern matches the relationship (see [transitions.md](transitions.md#pick-the-pattern)); no lateral slide between nav destinations or hierarchy levels.
7. Predictive back works; no key-event back handling.
8. Window size handled: compact, medium, expanded.
9. Loading states do not shift layout.
10. Compact screens follow [compact-thin.md](compact-thin.md#density-rules).
11. Accessibility list above passes, including in dark and high contrast.
12. Every experimental API is opted in at the smallest scope, with a comment on why.

Report findings as: screen, what breaks the rule, the fix (API name), and whether it was seen or inferred.
