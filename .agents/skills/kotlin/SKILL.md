---
name: kotlin
description: Kotlin conventions that ktlint and detekt miss in this repository. Use when writing, editing or reviewing any .kt or .kts file.
---

The [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html) apply. ktlint and detekt enforce
most of them here, formatting included. The rules below are the ones both let through. Comments follow the `anti-slop`
skill.

## Names

- Names are whole words: `index`, `error`, `response`. Type parameters are the exception.
- A class or file is named after its one responsibility: `LibrarySearching.kt`. `Manager`, `Helper`, `Util` and
  `Extensions` name none.
- An acronym of three letters or more is a word: `HttpSource`, `XmlParser`.
- A function that returns a changed copy is a participle (`sorted`), one that changes its receiver is a verb (`sort`).
- Constants and enum entries are `SCREAMING_SNAKE_CASE`. A top-level or `object` `val` is a constant when what it holds
  is deeply immutable, such as a list of strings.
- A test is a sentence in backticks that states the behavior: `keys stay inline until they near the input limit`. A
  screenshot test is the state it captures: `light`, `fontScale`.

## Order in a file

- Related functions sit together, whatever their visibility, in one direction: callers above what they call.
- An implementation keeps the member order of its interface.
- A nested class sits next to the code that uses it, or after the companion object when only other files use it.
- An extension function is `private` in the file of its one caller. One that every user of a type needs goes in the file
  of that type.

## Idioms

- **Expressions over assignment**: `if`, `when` and `try` return the value, instead of filling a `var` or repeating
  `return` in each branch.
- **Read-only collections** in parameters, properties and return types: `Set`, not `HashSet`.
- **`map` and `filter`** build a collection, and a `for` loop runs side effects. `forEach` is for a nullable receiver or
  the end of a chain.
- **`0..<count`**, not `0 until count`.
- **Templates over `+`**, and a raw string over `\n`.
- **Default values over overloads**, except in `:source-api`: a new parameter changes the signature that extensions were
  compiled against, so there it takes an overload.
- **A property** when reading it is cheap, cannot throw and gives the same answer until the state changes. Otherwise a
  function.
- **`infix`** only between two equals, like `to` and `zip`, and never to change the receiver.

```kotlin
// Passes both linters
var label = ""

if (count > 1) {
    label = "many " + name
} else {
    label = "one " + name
}

// Instead
val label = if (count > 1) "many $name" else "one $name"
```

## Errors

- A failure the caller should expect, such as no network or a missing file, is a value: a sealed `Result` or `Outcome`
  type, like `ChapterLoadResult`. An exception means a bug.
- Code that calls an extension or a plugin expects any exception from it, and turns it into a value there.
- The message of `require` and `check` carries the value received: `require(size > 0) { "size was $size" }`.
- A `@Suppress` has its reason in a comment beside it.

## KDoc

KDoc links a parameter where the sentence mentions it, `[name]`, in place of `@param` and `@return`.

## Done

`tools/check.sh` prints no problem for the modules you changed. Then reread every added line of the diff against each
section above.
