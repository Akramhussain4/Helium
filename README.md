# Helium

[![Maven Central](https://img.shields.io/maven-central/v/com.theakram/helium)](https://central.sonatype.com/artifact/com.theakram/helium)
[![CI](https://github.com/Akramhussain4/Helium/actions/workflows/ci.yml/badge.svg)](https://github.com/Akramhussain4/Helium/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

An HTML parser for Kotlin Multiplatform, written in pure Kotlin with no dependencies, that follows the
[WHATWG HTML parsing algorithm](https://html.spec.whatwg.org/multipage/parsing.html). It parses documents the way
browsers do, recovering from malformed markup instead of rejecting it.

## Installation

Helium is published to Maven Central. In a multiplatform project, add it to `commonMain`:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("com.theakram:helium:0.1.0")
        }
    }
}
```

On the JVM or Android, add it like any other dependency:

```kotlin
dependencies {
    implementation("com.theakram:helium:0.1.0")
}
```

### Supported platforms

| Platform     | Targets                                                                                       |
|--------------|-----------------------------------------------------------------------------------------------|
| JVM          | `jvm` (Java 11+, usable from Android)                                                         |
| JavaScript   | `js` (browser and Node.js)                                                                    |
| WebAssembly  | `wasmJs` (browser and Node.js)                                                                |
| Apple        | `iosArm64`, `iosSimulatorArm64`, `macosArm64`, `tvosArm64`, `tvosSimulatorArm64`, `watchosArm32`, `watchosArm64`, `watchosDeviceArm64`, `watchosSimulatorArm64` |
| Linux        | `linuxX64`, `linuxArm64`                                                                      |
| Windows      | `mingwX64`                                                                                    |
| Android NDK  | `androidNativeArm32`, `androidNativeArm64`, `androidNativeX86`, `androidNativeX64`            |

## Usage

```kotlin
val parser = HTMLParser()
val document = parser.parse("<title>Hello</title><p class=greeting>Hi <b>there</b>")

// Missing <html>, <head> and <body> elements are created, just as a browser would
val body = document.findChildElement("html")?.findChildElement("body")
val paragraph = body?.findChildElement("p")
paragraph?.getAttribute("class") // "greeting"

println(document.toTreeString())
```

```
| #document
|   <html>
|     <head>
|       <title>
|         "Hello"
|     <body>
|       <p>
|         class="greeting"
|         "Hi "
|         <b>
|           "there"
```

Each node is a `TreeNode` with a `type` (element, text, comment, doctype, …), `children`, `parent` and sibling
links, and for elements a `localName`, `namespace` and `attributes`. SVG and MathML content is placed in its own
namespace (see `Namespaces`). To change a tree, use `appendChild`, `insertBefore`, `removeChild`, `setAttribute` and
`removeAttribute`; `children` and `attributes` are read-only.

Malformed markup doesn't need special handling, but its parse errors are available afterwards, with the spec's error
code where it gives one (most tree construction errors have none, so their `code` is null):

```kotlin
parser.parse("<!doctype html><p>&notanentity</p>")
parser.errors // [ParseError(missing-semicolon-after-character-reference at position 22)]
```

A parser can be reused: every call to `parse` returns a new, independent document. Instances aren't thread-safe.

To parse markup as the contents of an element, the way setting `innerHTML` does, use `parseFragment` with that
element as the target. It returns a document fragment, and the target decides how the markup is read, so table rows
parse inside a `<tbody>`:

```kotlin
val target = TreeNode.createElement(localName = "tbody")
val rows = parser.parseFragment("<tr><td>1<td>2", target)
target.appendChild(rows) // moves the fragment's children, here one <tr>, into the <tbody>
```

By default, Helium parses like a browser with JavaScript enabled, so `<noscript>` content is raw text. To parse it
as markup instead, as a browser with JavaScript disabled does, create the parser with `HTMLParser(scriptingEnabled = false)`.

To turn a tree back into HTML, use `innerHtml()` for a node's contents and `outerHtml()` for the node itself. For
elements, these give what the DOM's `innerHTML` and `outerHTML` give. They follow the spec's
[serialization algorithm](https://html.spec.whatwg.org/multipage/parsing.html#serialising-html-fragments): text is
escaped, void elements like `<br>` get no end tag, and a template's contents are written out:

```kotlin
val paragraph = parser.parseFragment("<p class=greeting>Fish &amp; chips<br>", TreeNode.createElement("div")).firstChild!!
paragraph.outerHtml() // <p class="greeting">Fish &amp; chips<br></p>
paragraph.innerHtml() // Fish &amp; chips<br>
```

The serializer also writes out the tags the parser inserted, so `parser.parse("<p>Hi").innerHtml()` gives
`<html><head></head><body><p>Hi</p></body></html>`.

If you parsed with `HTMLParser(scriptingEnabled = false)`, serialize with `innerHtml(scriptingEnabled = false)` too.
The tree doesn't record the flag. With the default `true`, `<noscript>` text is written unescaped, and text that the
parser decoded from character references, such as `&lt;img onerror=...&gt;`, becomes live markup in the output.

## Status

Helium is pre-1.0 and its API may change between minor versions.

Conformance is measured against the standard conformance suite for HTML parsers, which started in
[html5lib-tests](https://github.com/html5lib/html5lib-tests); its tree construction tests now live in
[web-platform-tests](https://github.com/web-platform-tests/wpt/tree/master/html/syntax/parsing/resources):

- **Tokenization:** produces the expected tokens in all 7,049 html5lib tokenizer test runs, and the expected parse
  errors in 7,045. The spec has changed since three of the others were written, and the fourth lists two errors in
  another order; see
  [`KnownTokenizerFailures`](html-parser/src/commonTest/kotlin/com/theakram/helium/tokenizer/helpers/KnownTokenizerFailures.kt).
  `xmlViolation.test` isn't run, since it tests a conversion to XML that Helium doesn't do.
- **Tree construction:** passes all 3,898 test runs, document and fragment tests alike, each with scripting enabled
  and disabled where the test allows both. The `scripted_*` tests aren't run, since they need a JavaScript engine.
- **Tree construction errors:** reports as many parse errors as the suite lists in 3,511 of 3,651 test runs. The
  suite's lists differ from the spec in the other 140, and `processing-instructions.dat` isn't counted, since it lists
  no errors. Each difference is explained in
  [`KnownErrorCountDifferences`](html-parser/src/commonTest/kotlin/com/theakram/helium/treebuilder/KnownErrorCountDifferences.kt).
- **Serialization:** serializing the tree that Helium parses for each tree construction test and parsing the result
  gives the same tree in 3,729 of 3,904 runs, which include the `scripted_*` tests. The spec's own rules keep the other 175 from round-tripping, such as
  misnested `<a>` elements and `<plaintext>`; see
  [`KnownRoundTripDifferences`](html-parser/src/commonTest/kotlin/com/theakram/helium/treebuilder/KnownRoundTripDifferences.kt).

### What Helium doesn't do

Helium is only a parser and serializer. It has no CSS, selectors, layout or rendering, and runs no scripts. These
parts of the parsing spec are left out:

- **Decoding bytes:** Helium parses a `String`, so decode the input first. It doesn't detect the encoding from a byte
  order mark or a `<meta charset>`. If your decoder keeps the byte order mark, as Java's UTF-8 decoder does, remove the
  leading `\uFEFF`: the parser takes it for text, which puts the document in quirks mode.
- **Incremental parsing:** the whole input is parsed at once, without `document.write()`.
- **Declarative shadow roots:** a `<template shadowrootmode>` is parsed as an ordinary template.
- **iframe `srcdoc` documents:** these are parsed like any other, so one without a doctype is in quirks mode.

### Parsing untrusted HTML

Helium is a parser, not a sanitizer: scripts and event handler attributes stay in the tree and in what `outerHtml()`
gives.

Limit the size of input you don't trust. Ordinary markup takes time and memory proportional to its length, but the
spec's algorithm is quadratic in both for some input made for it. Formatting elements left open are opened again in
every following paragraph, so 50 KB of markup can make a tree that fills a 1 GB heap, and 200 KB with 20,000 levels of
nested form controls or formatting elements can take ten seconds or more.

Nesting depth isn't limited, and deep trees don't overflow the stack.

## Building

The tokenizer tests use html5lib-tests as a git submodule, so clone with submodules:

```shell
git clone --recurse-submodules https://github.com/Akramhussain4/Helium.git
./gradlew check
```

`check` runs the tests on every target the host can run. Running the Apple tests on macOS needs Xcode, not just the
Command Line Tools. It also fails if the public API changed without an
updated API dump; run `./gradlew updateKotlinAbi` to update it after an intentional change.

The tree construction tests are copied from web-platform-tests into `html-parser/src/commonTest/resources/tree-construction`.
To update them, run `scripts/update-tree-construction-tests.sh` with a web-platform-tests commit. After updating the
html5lib-tests submodule, regenerate `TokenizerTest3` with `python3 scripts/generate-tokenizer-test3.py`.

## Contributing

Bug reports and pull requests are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md). Report security problems privately,
as [SECURITY.md](SECURITY.md) says.

## License

Helium is available under the [MIT License](LICENSE). It includes data from the WHATWG HTML Living Standard; see
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
