# Changelog

All notable changes to this project are documented here. The format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project follows
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- New module `helium-select`: `querySelector`, `querySelectorAll`, `matches` and `closest` with CSS selectors. It isn't
  published yet

### Changed

- The tokenizer allocates less memory for tags, attributes and text
- The first named character reference in a process no longer builds a lookup table, which allocated about 2.8 MB on the
  JVM
- `TreeNode.children` and `TreeNode.attributes` can no longer be changed from Java or by casting them to a mutable list
- Parsed trees take less memory: most nodes are 56 bytes on the JVM instead of 136, not counting their contents

## [0.2.0] - 2026-12-29

### Added

- `ParserLimits` limits the input length, nesting depth and number of nodes. The parser throws a
  `ParserLimitExceededException` for input that goes over a limit. There are no limits by default
- `ParseError.location` has the line, column and offset of an error in the original input
- `TreeNode.descendants()`, `getElementById()`, `textContent` and a readable `toString()`

### Changed

- Parsing follows the HTML spec as of December 2026:
  - `<selectedcontent>` leaves out scripts, frames, `embed` and `object`, and is updated in more cases
  - `<selectedcontent>` in a `<select multiple>` has a copy of every option
  - Options inside `<selectedcontent>` no longer belong to the `<select>`
  - `<template for>` parses its contents as SVG or MathML when it patches an SVG or MathML element, and no longer
    patches `annotation-xml` or MathML text elements
  - Most unmatched end tags in SVG or MathML directly in a `<template>` are ignored
  - Removing a form or a control resets form owners in more cases
- `HTMLParser.parse` ignores a byte order mark at the start of the input
- `HTMLParser.parseFragment` throws `IllegalArgumentException`, not `IllegalStateException`, for a target it can't
  parse in
- `TreeNode`'s `create` functions, and `setAttributeNS` with a prefix, throw `IllegalArgumentException` for names or
  data that the DOM doesn't allow
- Changing attributes of a node that isn't an element throws `IllegalStateException`
- Parsing is faster, most of all for text and scripts

### Fixed

- `<template for>` and removing nodes no longer overflow the stack in very deep markup
- Many inputs that took seconds or minutes now parse quickly, such as many unmatched `</h1>` tags in deep markup
- Going through many siblings with `nextSibling` or `previousSibling` is no longer slow

## [0.1.0] - 2026-12-27

- `HTMLParser.parse` parses documents and `HTMLParser.parseFragment` parses markup as an element's contents, following
  the WHATWG HTML parsing algorithm, with scripting enabled or disabled. Tree construction passes every test in the
  conformance suite that doesn't need a JavaScript engine
- `HTMLParser.errors` lists the parse errors of tokenization and tree construction, with the spec's code for those that
  have one
- `TreeNode.innerHtml()` and `TreeNode.outerHtml()` serialize a tree back to HTML with the spec's fragment
  serialization algorithm
- `TreeNode`'s methods change trees and attributes as the DOM does, matching attribute names and namespaces the same
  way. `children`, `attributes` and `parent` are read-only, so a tree's links stay consistent
- `TreeNode.formOwner` is a form-associated element's form owner
- `selectedcontent` elements reflect their select element's selected option, while parsing and when the tree changes
- Deeply nested markup doesn't overflow the stack
- Targets JVM, JS, Wasm and Kotlin/Native (Apple, Linux, Windows and Android NDK), with no dependencies

[Unreleased]: https://github.com/Akramhussain4/Helium/compare/v0.2.0...master
[0.2.0]: https://github.com/Akramhussain4/Helium/releases/tag/v0.2.0
[0.1.0]: https://github.com/Akramhussain4/Helium/releases/tag/v0.1.0
