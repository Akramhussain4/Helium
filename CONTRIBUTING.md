# Contributing

## Reporting a bug

Open an issue with the smallest HTML that shows the problem, the tree you expected and the one Helium gave
(`toTreeString()` prints it). If a browser parses it differently, say which. Report security problems as
[SECURITY.md](SECURITY.md) says instead.

## What fits

Helium implements the parsing and serializing parts of the [HTML spec](https://html.spec.whatwg.org/multipage/parsing.html),
and the parts of the DOM they need. CSS, selectors, rendering and script execution are out of scope. For a larger
change, open an issue first.

The spec decides what is correct, not what another parser does. Code follows the spec's algorithms step by step, with
a link to the section and the step numbers in comments, so please keep to that.

## Building and testing

Clone with submodules, since the tokenizer tests are in one:

```shell
git clone --recurse-submodules https://github.com/Akramhussain4/Helium.git
```

CI checks the public API and runs the tests on the JVM, JS, Wasm, Linux x64 and Windows x64. The Apple tests run before
each release. Before opening a pull request, run the ones that work on both macOS and Linux:

```shell
./gradlew jvmTest checkKotlinAbi jsNodeTest wasmJsNodeTest
```

Native tests only run on their own OS: `linuxX64Test`, `mingwX64Test` or `macosArm64Test`. Elsewhere Gradle skips them
without failing, but `./gradlew compileTestKotlinLinuxX64` still catches code that Kotlin/Native rejects.

- Add a test that fails without your change.
- Don't put commas in test names: Kotlin/Native rejects them, and the JVM tests don't notice.
- If you change the public API on purpose, run `./gradlew updateKotlinAbi` and commit the updated dump.

`./gradlew check` runs every target your machine can. On macOS it needs Xcode, not just the Command Line Tools.

## Conformance tests

All 7,046 tokenizer runs give the expected tokens and parse errors.

The tree construction tests record each known difference, with the reason:

- [`KnownErrorCountDifferences`](html-parser/src/commonTest/kotlin/com/theakram/helium/treebuilder/KnownErrorCountDifferences.kt):
  140 of 3,651 tree construction runs report another number of parse errors
- [`KnownRoundTripDifferences`](html-parser/src/commonTest/kotlin/com/theakram/helium/treebuilder/KnownRoundTripDifferences.kt):
  175 of 3,904 trees change when they are serialized and parsed again, because of the spec's own rules

If your change removes a difference, remove its entry. Adding an entry needs a quote from the spec that shows why the
suite is wrong.

The `scripted_*` tree construction tests only take part in the round trips, since their expected trees need a JavaScript
engine. `xmlViolation.test` isn't run, since it tests a conversion to XML that Helium doesn't do.

To update the suites:

- **Tree construction:** run `scripts/update-tree-construction-tests.sh` with a web-platform-tests commit.
- **Tokenizer:** update the html5lib-tests submodule, then run `python3 scripts/generate-tokenizer-test3.py`.

## What Helium leaves out

- **Encoding detection.** It parses a `String`. Decode bytes first.
- **Incremental parsing.** It parses the whole input at once.
- **Declarative shadow roots.** `<template shadowrootmode>` is an ordinary template.
- **iframe `srcdoc` documents.** Without a doctype, they get quirks mode.

## Parser comparison

The first chart in the README shows how many
[browser parsing tests](https://github.com/web-platform-tests/wpt/tree/master/html/syntax/parsing/resources) each parser
passes. Run `scripts/compare-parsers/run.sh` to measure it yourself.

| Parser                | All 1,931 tests | Without processing instructions (1,800) |
|-----------------------|-----------------|------------------------------------------|
| Helium 0.1.0          | 1,931 (100%)    | 1,800 (100%)                             |
| jsoup 1.24.1          | 1,904 (98.6%)   | 1,773 (98.5%)                            |
| Validator.nu 26.12.22 | 1,836 (95.1%)   | 1,792 (99.6%)                            |
| Ksoup 0.2.6           | 1,524 (78.9%)   | 1,480 (82.2%)                            |

- Helium is developed against these tests.
- Processing instructions are new in HTML since June 2026. Validator.nu and Ksoup don't support them yet.
- Validator.nu is the parser inside the Nu Html Checker.
- Only trees count, not parse errors. Tests that need JavaScript, or scripting on or off, are left out.

The second chart shows how fast each parser is. To measure it yourself, save some pages and run
`scripts/compare-parsers/run.sh page.html...` while nothing else is running.

| Parser                | MB/s |
|-----------------------|------|
| Helium, unreleased    | 114  |
| Helium 0.1.0          | 54   |
| jsoup 1.24.1          | 202  |
| Validator.nu 26.12.22 | 32   |
| Ksoup 0.2.6           | 163  |

- Measured on an Apple M5 with Java 21, in December 2026.
- The pages are the [parsing](https://html.spec.whatwg.org/multipage/parsing.html) and
  [form elements](https://html.spec.whatwg.org/multipage/form-elements.html) chapters of the HTML spec, 1.3 MB together.
- Other pages, computers and platforms give other numbers.

After a Helium release, or a test or parser update, run the script again. Then update the tables, the alt texts in the
README, and the `docs/parsing-*.svg` files. The longest bar in each chart is 440 wide.

## License

Contributions are licensed under the [MIT License](LICENSE).
