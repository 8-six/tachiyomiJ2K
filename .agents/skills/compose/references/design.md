# Design decisions

What the owner decided after comparing Tachi with J2K screen by screen. Where a screen disagrees with this file, the
screen is wrong, unless it is under [Exceptions](#exceptions).

For anything not here, J2K decides layout, order, sizes and words. Material 3 decides touch targets, contrast, states
and accessibility.

## Lists

- **Every list of a screen sits on cards**, works included: library list, Recents, history, upcoming, duplicates and
  source results. Only grids and carousels of covers lie on the background.
- **Card**: outer corner 20, inner corner 3, 2 between rows, 16 to the side of the screen. The corners follow the
  corners setting. The color is `surfaceContainerHigh`, for chapters as well.
- **Rows that a row opened**: on the same card, and each level goes 39% closer to the background and starts 16 further
  in: `TachiCardDepth`, which `TachiFoldRows` already is. Rows under a title that folds are not inside of a card, so
  they keep the card's color.
- **Cover in a row**: 40×40 in a row of one or two lines, 60×80 in a taller one. The corner is `shapes.small`.
- **Icon of a source or an extension**: 32.
- **Source, extension, store or language in a list**: `TachiCompactRow`, as high as a chapter. The title over a source's
  covers is the same row, straight on the background.
- **Badge of a cover**: the library's pill, at the top start and 3 past the corner. In library, Duplicate and Merged use
  the same one. In a list it stands at the end of the row.

## Text

| Text                                                 | Style         | Color              |
| ---------------------------------------------------- | ------------- | ------------------ |
| Title of a work in a row                             | `titleMedium` | `onSurface`        |
| Title of a setting                                   | `bodyLarge`   | `onSurface`        |
| Title of a source, an extension, a store or language | `bodyMedium`  | `onSurface`        |
| Second line of a row                                 | `bodySmall`   | `onSurfaceVariant` |
| Section title that only names its group              | `titleSmall`  | `onSurface`        |
| Section title that folds its rows: `TachiFoldTitle`  | `titleSmall`  | `onSurface`        |
| Section title with controls: sort or filter          | `titleMedium` | `onSurface`        |

`primary` is for what is chosen or can be tapped. Information stays in `onSurfaceVariant`, and a problem is in `error`.

## Actions

- **Main button**: on a screen it floats at the end, a `TachiExtendedFab` in `primary`, with a second choice before it
  as `isSecondary`. It is there only while it can act. In a sheet it is at the bottom, to the right of the other choice,
  the two joined. A form that is longer than the screen has "Save" at the top instead.
- **Search**: a `TachiSearchBar` under the title, which stays in place while it is used. On the main tabs its icon
  becomes an arrow that leaves the search (`hasBackArrow`). Other pages have their arrow at the top. The X only clears
  the text.
- **Menu**: three rows cover it, `TachiMenuAction` with its icon, `TachiMenuCheck` for what is on or off, which leaves
  the menu open, and `TachiMenuChoice` for one of many, with the chosen one in `primary`. The order is what acts on the
  page, how the page looks, where it leads, and last what removes, in `error`, with a `TachiMenuDivider` between groups.
  An item lives in one menu of a page, and a selection is the exception. What few people use waits in a page behind
  "More": `TachiMenuPages`, with `TachiMenuTitle` to go back.
- **Long press**: on a cover it starts the selection, and on the header of a category it updates that category. On the
  filter button it clears the filters.
- **Selecting works or chapters**: the top bar becomes `TachiSelectionTopBar`, with close, the count, and select all and
  invert, which the library keeps in a menu. `TachiSelectionActions` takes the bottom, over the tabs, with the rest
  under "More".
- **One choice of many**: two or three short options are connected buttons in the row. More open a bottom sheet with the
  radio at the end, and a tap picks and closes. Inside a sheet the choice opens a dialog, so sheets never stack.
- **Number**: a `−`, the value and a `+`, for a reader who wants one step more or less. A slider is for what is judged
  by eye while it moves, such as brightness, a color channel or the page.
- **Settings in a sheet**: one list of cards without tabs, the most used first. What few people change waits in a fold
  whose second line says what is set.
- **More than one action on a row or a header**: a single `⋮` with a menu. What has options opens as a page of that menu
  (`TachiMenuPages`), with the chosen one checked.
- **Confirm what cannot be undone**: the confirm button is in `error`, as for deleting downloads or clearing data.
  Marking as read, or a removal that offers Undo, keeps `primary`.
- **Chapter download button**: `ChapterDownloadButton` everywhere. A tap downloads or retries. In the other states it
  opens a menu: download now, cancel or delete, whichever the state allows.

## Exceptions

- The library's title folds while its search is open, which leaves room for the last searches and the terms below.
- The library's filters go through on, its opposite and off, so a row that is on stands out with a check or an X instead
  of a checkbox.
- The library's panel has tabs, because its categories are a page of their own. Every page has the same height, so the
  sheet stays still.
- Sort and filter of the chapters are a menu on the filter button, so the list changes in view behind it.
- The title of a chapter in the list of its work is `bodyMedium`, as in J2K, because that list is long.
- The covers of the work's header, the grids, the suggestions and the global search keep their own sizes.
