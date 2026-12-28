# Helium

[![Maven Central](https://img.shields.io/maven-central/v/com.theakram/helium)](https://central.sonatype.com/artifact/com.theakram/helium)
[![CI](https://github.com/Akramhussain4/Helium/actions/workflows/ci.yml/badge.svg)](https://github.com/Akramhussain4/Helium/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

An HTML parser for Kotlin Multiplatform. Helium follows the
[WHATWG parsing algorithm](https://html.spec.whatwg.org/multipage/parsing.html), so it reads HTML the way browsers do,
malformed markup included. It's pure Kotlin with no dependencies.

## Comparison

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/parsing-tests-dark.svg">
  <img alt="Share of 1,931 browser HTML parsing tests passed: Helium 100%, jsoup 98.6%, Validator.nu 91.6%, Ksoup 78.9%" src="docs/parsing-tests-light.svg" width="720">
</picture>

|                         | Helium               | jsoup        | Validator.nu | Ksoup                |
|-------------------------|----------------------|--------------|--------------|----------------------|
| Tests passed (of 1,931) | 1,931                | 1,904        | 1,768        | 1,524                |
| Platforms               | Kotlin Multiplatform | JVM, Android | JVM          | Kotlin Multiplatform |
| CSS selectors           | No                   | Yes          | No           | Yes                  |

These are the [tests browsers run](https://github.com/web-platform-tests/wpt/tree/master/html/syntax/parsing/resources),
and Helium is developed against them. Tests that need JavaScript, or scripting to be on or off, are left out.

Some tests cover features newer than the releases compared. Without the 131 tests with processing instructions, which
HTML got in June 2026, Validator.nu passes 95.8% and Ksoup 82.2%. Validator.nu 1.4.16 is the latest release of that
parser on its own, but it is from 2020, so it also misses later changes, such as those to `<select>`.

To check the numbers, run [`scripts/compare-parsers/run.sh`](scripts/compare-parsers/run.sh).

## Installation

```kotlin
dependencies {
    implementation("com.theakram:helium:0.1.0")
}
```

In a multiplatform project, add it to `commonMain.dependencies`. Helium supports:

- JVM (Java 11+) and Android, including the Android NDK
- JavaScript and WebAssembly (`wasmJs`), in browsers and Node.js
- iOS, macOS, tvOS and watchOS, on ARM only: no Intel Macs or Intel simulators
- Linux (x64 and ARM64) and Windows (x64)

## Usage

### Parse a document

```kotlin
val parser = HTMLParser()
val document = parser.parse("<title>Hello</title><p class=greeting>Hi <b>there</b>")

// The missing <html>, <head> and <body> are added, as in a browser
val paragraph = document.findChildElement("html")?.findChildElement("body")?.findChildElement("p")
paragraph?.getAttribute("class") // "greeting"
paragraph?.outerHtml()           // <p class="greeting">Hi <b>there</b></p>
```

`parse` returns a tree of `TreeNode`s, which `toTreeString()` prints. Change it with methods such as `appendChild`,
`removeChild` and `setAttribute`. A parser can be reused, but isn't thread-safe.

### Parse a fragment

`parseFragment` works like setting `innerHTML`: the target element decides how the markup is read.

```kotlin
val target = TreeNode.createElement(localName = "tbody")
target.appendChild(parser.parseFragment("<tr><td>1<td>2", target))
target.innerHtml() // <tr><td>1</td><td>2</td></tr>
```

### See parse errors

```kotlin
parser.parse("<!doctype html><p>&notanentity</p>")
parser.errors // [ParseError(missing-semicolon-after-character-reference at position 22)]
```

### Turn scripting off

By default, `<noscript>` content is text, as in a browser with JavaScript on. To parse it as markup, turn scripting off,
and do the same when you serialize. Otherwise escaped text inside `<noscript>` can come out as live markup.

```kotlin
val noScriptParser = HTMLParser(scriptingEnabled = false)
noScriptParser.parse("<noscript><p>Hi</noscript>").innerHtml(scriptingEnabled = false)
```

## Untrusted HTML

- **Helium isn't a sanitizer.** Scripts and event handlers stay in the tree and in the HTML it writes.
- **Limit the input size.** Ordinary HTML parses in linear time, but for some crafted input time or memory grows with
  the square of its length or faster, so 50 KB can fill a 1 GB heap. Some examples:
  - many unclosed formatting elements with different attributes, such as `<b a><b b>`, which the spec repeats in every
    later paragraph
  - form controls, options, elements with an ID and misnested formatting elements in very deep markup
  - many `<selectedcontent>` elements in one `<select>`, which each copy the selected option

`ParserLimits` makes the parser throw a `ParserLimitExceededException` for input that is too long or nested too deeply:

```kotlin
val parser = HTMLParser(ParserLimits(maxInputLength = 100_000, maxDepth = 100))
```

Neither limit is on by default. `maxDepth` stops trees too deep for code that goes through them recursively, and parsing
work that grows with the depth. Neither limit keeps a parse from running out of memory: 1,200 characters of `<select>`
elements nested in templates in each other's options can fill a 1 GB heap at a depth of less than 100.

## Conformance

Helium builds the right tree in all 3,898
[web-platform-tests](https://github.com/web-platform-tests/wpt/tree/master/html/syntax/parsing/resources) tree
construction runs that don't need a JavaScript engine, and the right tokens in all 7,049
[html5lib](https://github.com/html5lib/html5lib-tests) tokenizer runs. It reports different parse errors
in 4 tokenizer runs and a different number of them in 140 tree construction runs, [each with a reason](CONTRIBUTING.md#conformance-tests).

It doesn't do CSS, selectors, rendering or scripts, and leaves out these parts of the parsing spec:

- **Encoding detection:** it parses a `String`, so decode bytes first and remove any leading `\uFEFF`.
- **Incremental parsing:** the whole input is parsed at once.
- **Declarative shadow roots:** `<template shadowrootmode>` is an ordinary template.
- **iframe `srcdoc` documents:** without a doctype, they get quirks mode.

Helium is pre-1.0, so its API may change between minor versions.

## Contributing

Bug reports and pull requests are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md). Report security problems as
[SECURITY.md](SECURITY.md) says.

## License

[MIT](LICENSE). Helium includes data from the WHATWG HTML Living Standard; see
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
