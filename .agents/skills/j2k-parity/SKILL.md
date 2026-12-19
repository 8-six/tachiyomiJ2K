---
name: j2k-parity
description: >-
  Compares a Tachi screen or behavior with upstream TachiyomiJ2K, read from git with
  `git show origin/master:<path>`, and records each intended difference in
  docs/references/j2k-divergences.md under the next free D-id, or as an ADR when it is a decision.
  Use when you port, build or review a screen or behavior that J2K has, when a device test shows a
  difference from J2K, and before you call a parity block done.
---

# J2K parity

Tachi follows J2K behavior and layout first (ADR `0001-follow-j2k-parity` in `docs/adr/`), with
Material 3 Expressive where J2K has no stronger answer. A difference is either a bug to fix or a
recorded divergence. Removing a J2K ability needs the owner's decision in an ADR.

## Where J2K lives

The J2K app is read-only history in the same repository. Never check it out over the work tree.

| Ref | Content |
| --- | --- |
| `origin/master` | J2K stable app: `app/src/main/java/eu/kanade/tachiyomi/` and `app/src/main/res/` |
| `origin/feat/novel-support` | J2K with novels, LNReader plugins and the novel reader, when the branch is fetched |

```bash
git ls-tree -r --name-only origin/master -- app/src/main/java/eu/kanade/tachiyomi/ui/library
git grep -n "<symbol or string>" origin/master -- app/src/main
git show origin/master:app/src/main/java/eu/kanade/tachiyomi/ui/library/LibraryController.kt
git show origin/master:app/src/main/res/values/strings.xml | grep -n "<string name>"
git show origin/master:app/src/main/res/layout/<layout>.xml
```

J2K uses Conductor controllers, presenters and XML layouts; Tachi uses Compose screens, ViewModels
and reducers in `feature/*` (see the module map in `AGENTS.md`). Port the behavior, not the
architecture.

## Compare

1. Find the J2K entry points: the controller or activity, its presenter, the layout and menu XML,
   the strings, the preference keys (`PreferenceKeys` and `PreferencesHelper`) and any adapter or
   sheet the screen opens.
2. List what the user can see and do there: sections and their order, actions, menu items and
   their visibility rules, defaults, empty, loading and error states, long-press and swipe
   gestures, dialogs and sheets, what is saved and where, and what happens on Back and rotation.
3. Read the Tachi side in the matching `feature/*` module and its spec in `docs/product-specs/`.
   Check `docs/references/j2k-divergences.md` for differences already recorded.
4. On a device, compare the two apps screen by screen with the `device-test` skill (J2K 1.8.1 is
   the installed reference).
5. Sort every difference:

| Kind | Action |
| --- | --- |
| Tachi is missing a J2K behavior or does it wrong | Fix it in the same change, with a test |
| Different on purpose, local in scope (a bug J2K has, a security limit, a platform constraint, an M3 Expressive form of the same behavior) | Record a divergence |
| A choice between alternatives that later work must follow (drop a feature, keep or change persisted keys, a size budget) | Write an ADR, then reference it from the divergence |
| Equal after checking | Add it to "Checked and kept equal" in the divergences file when it was in doubt |

Preference keys, backup fields and the extension and plugin ABI stay compatible with J2K: a change
there is always an ADR, never only a divergence.

## Record a divergence

The file is `docs/references/j2k-divergences.md`. Find the next free id; ids are never reused:

```bash
grep -o "^### D-[0-9]*" docs/references/j2k-divergences.md | sed "s/.*D-//" | sort -n | tail -1
```

Add one to that number. Work in parallel branches can collide: check the open branches the same way
before you commit, and take the next number above all of them.

Add a section in the format the file's header describes, in the same commit as the change:

```markdown
### D-<n> <short title>

- **J2K**: what J2K does, with the file it does it in.
- **Tachi**: what Tachi does.
- **Why**: the defect, risk or constraint.
- **Evidence**: the commit and the test; a device run only when one happened.
- **Risk**: what a user or an extension author can notice.
```

Then name the id in the "Differences from J2K" section of the matching spec in
`docs/product-specs/`, and in the changelog line when the difference is user-visible.

## Record a decision

Copy `.agents/skills/validate-docs/assets/adr.md` to `docs/adr/NNNN-verb-slug.md` with the next free
number, fill Context, Decision, Consequences and Alternatives, and link the divergence id. Run
`check_docs.py` from the `validate-docs` skill.

## Done

- Every difference found is fixed, recorded with a D-id, or covered by an ADR.
- The spec's "Differences from J2K" section lists the ids.
- The report says what was compared in code, what on a device, and what was not compared.
