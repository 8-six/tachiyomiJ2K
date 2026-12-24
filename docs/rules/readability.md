---
id: readability
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Readability

Code must not be cramped. Add the blank lines that a human reader would add to separate ideas.

## Enforced by tools

| Rule                                                                                          | Tool                                                                              |
| --------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------- |
| Maximum line length 120                                                                       | ktlint, `.editorconfig`                                                           |
| At most one consecutive blank line                                                            | ktlint `no-consecutive-blank-lines`                                               |
| No blank line before `}`                                                                      | ktlint `no-blank-line-before-rbrace`                                              |
| No blank line after `{` of a function or class body                                           | ktlint `no-empty-first-line-in-method-block`, `no-empty-first-line-in-class-body` |
| Blank line before `if`, `when`, `for`, `while`, `do`, `try`, `return`, `throw` (rule 1 below) | `tachi:blank-line-before-statement` (autocorrects)                                |
| Blank line after a multi-line block (rule 2 below)                                            | `tachi:blank-line-after-block` (autocorrects)                                     |
| Blank line between declarations and the code after them (rule 3 below)                        | `tachi:blank-line-after-declarations` (autocorrects)                              |
| Class members in order: properties and `init`, secondary constructors, functions, companion   | `tachi:class-member-order` (reports only)                                         |
| Overloads of a function next to each other                                                    | `tachi:overloads-adjacent` (reports only)                                         |
| Screens use the components of `core/ui`, not Material's raw ones                              | `tachi:raw-component` (reports only)                                              |
| JSON, YAML, TOML, Markdown layout, 2-space indent, no trailing commas in JSON                 | dprint                                                                            |

## Blank line rules

The custom ktlint ruleset `tachi` (`tools/ktlint-rules`) enforces rules 1 to 3, and `ktlintFormat`
fixes them. Run `./gradlew ktlintFormat` instead of spacing code by hand. Rule 4 comes from the
standard ktlint rules, except a blank line after `{` of a lambda, which reviewers check.

1. A blank line before `if`, `when`, `for`, `while`, `do`, `try`, `return` and `throw` when the
   statement is not the first statement in its block.
2. A blank line after the closing `}` of a multi-line block when another statement follows in the
   same block.
3. A blank line between a group of `val`/`var` declarations and the logic that follows.
4. At most one consecutive blank line. No blank line right after `{` or right before `}`.

The rules apply to statements in function bodies, lambdas and blocks. They do not apply to class
members, to the first statement of a block, or to a one-line expression such as `if (x) return y`.
`else`, `else if`, `catch` and `finally` continue their statement: never put a blank line before
them.

Before:

```kotlin
fun progress(chapters: List<Chapter>): Float {

    val read = chapters.count { it.read }
    val total = chapters.size
    if (total == 0) {
        return 0f
    }
    chapters.forEach {
        log(it)
    }
    return read.toFloat() / total
}
```

After:

```kotlin
fun progress(chapters: List<Chapter>): Float {
    val read = chapters.count { it.read }
    val total = chapters.size

    if (total == 0) {
        return 0f
    }

    chapters.forEach {
        log(it)
    }

    return read.toFloat() / total
}
```

## YAML, JSON and TOML

- 2-space indent everywhere (dprint).
- YAML: a blank line between top-level keys, between jobs, and between steps. dprint keeps these
  blank lines but does not add them, so add them by hand.
- JSON: no trailing commas, 2 spaces (dprint).
- TOML: a blank line between tables. Group related keys and separate the groups with one blank line.

Before:

```yaml
on:
  push:
jobs:
  test:
    steps:
      - uses: actions/checkout@<sha> # v7.0.1
      - run: ./gradlew unitTest
```

After:

```yaml
on:
  push:

jobs:
  test:
    steps:
      - uses: actions/checkout@<sha> # v7.0.1

      - run: ./gradlew unitTest
```
