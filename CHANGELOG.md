# Changelog

All notable changes to this project are documented here. The format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project follows
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

First release, as 0.1.0.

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

[Unreleased]: https://github.com/Akramhussain4/Helium/commits/master
