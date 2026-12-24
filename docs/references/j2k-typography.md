---
id: j2k-typography
type: reference
status: active
scope: repo
updated: 2026-12-24
---

# J2K text styles

Read from `origin/master`: `values/styles.xml`, `values/themes.xml` and the layouts named below. J2K
uses Material 3's `TextAppearance.Material3.*`, so `core/designsystem/.../theme/Type.kt` keeps
Compose's Material 3 scale, size, weight, line height and letter spacing per role. The family is the
system font unless the user picks another. Sizes are in sp.

| Text                      | J2K                                  | Tachi                               |
| ------------------------- | ------------------------------------ | ----------------------------------- |
| Big tab title             | HeadlineLarge 32/40                  | `headlineLarge`                     |
| Big title, short window   | HeadlineMedium 28/36                 | `headlineMedium`                    |
| Collapsed toolbar title   | TitleLarge at 20                     | `titleLarge` at 20                  |
| Search card title         | TitleLarge at 16                     | `bodyLarge` (16/24)                 |
| Search card subtitle      | 12                                   | 12                                  |
| Category header and sort  | LabelLarge 14, medium                | `titleSmall` / `labelLarge` (14/20) |
| Library list title        | LabelLarge at 16                     | `labelLarge` at 16                  |
| Library list subtitle     | BodyMedium 14                        | `bodyMedium`                        |
| Recents row title         | TitleMedium 16, medium               | `titleMedium` (16/24)               |
| Recents section heading   | HeadlineSmall 24                     | `headlineSmall`                     |
| Grid title over the cover | LabelMedium 12                       | `labelMedium`                       |
| Grid title under it       | BodySmall 12                         | `bodySmall`                         |
| Cover badge               | BodySmall 12                         | `bodySmall` at 12                   |
| Source header             | TitleSmall 14, medium                | `titleSmall`                        |
| Chips                     | LabelLarge at 13                     | `labelLarge` at 13                  |
| Buttons                   | LabelLarge 14, medium                | `labelLarge`                        |
| Tabs                      | TitleSmall 14, letter spacing 0      | `titleSmall` (0.1 letter spacing)   |
| Settings row              | BodyLarge 16, summary BodyMedium 14  | `bodyLarge` / `bodyMedium`          |
| Dialog                    | HeadlineSmall 24, body BodyMedium 14 | `headlineSmall` / `bodyMedium`      |
