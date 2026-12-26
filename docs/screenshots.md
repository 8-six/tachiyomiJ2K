# Screenshots

Every `XContent` is recorded by Roborazzi in the unit tests, one PNG per state in the
`src/test/screenshots` folder of its module. CI compares them, so a change of look needs new images.
The scripts are in `tools/screenshots` and run from the root of the checkout.

## Record

```bash
tools/screenshots/record.sh                     # every module with images
tools/screenshots/record.sh :feature:browse     # one module
```

A change in `:core:ui` or `:core:designsystem` shows in every module: record all of them.

## Look at them

```bash
pip install pillow
tools/screenshots/contact_sheet.py --changed --out build/sheets
tools/screenshots/contact_sheet.py --changed --match Light --out build/sheets
tools/screenshots/contact_sheet.py feature/browse/src --out build/sheets
```

It puts the images side by side on large sheets and prints which files are on each. `--changed`
takes what git sees as changed, `--match` filters by name, and `--columns`, `--rows` and `--width`
set the size. Look at the sheets before you commit the images.

## Find text that ignores the chosen font

```bash
pip install pillow fonttools
tools/screenshots/font_check.sh build/font-check
tools/screenshots/font_check.sh build/font-check :feature:browse
```

It records the last commit in a temporary worktree where the rounded font draws every letter as a
box. A text that can still be read on the sheets does not follow Settings > Appearance > Font. Only
code, versions and logs (monospace), novels with a font of their own and letters that the font lacks
may.
