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

CI checks the public API and runs the tests on the JVM, JS, Wasm, Linux x64, Windows x64 and macOS arm64. Before opening
a pull request, run the ones that work on both macOS and Linux:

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

The tests record each known difference, with the reason:

- [`KnownTokenizerFailures`](html-parser/src/commonTest/kotlin/com/theakram/helium/tokenizer/helpers/KnownTokenizerFailures.kt):
  4 of 7,049 tokenizer runs report other parse errors, or in another order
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

After updating the tree construction tests, or the parser versions in `scripts/compare-parsers/run.sh`, run that script
and update the README's comparison: its text, table and alt text, and the labels, bar widths (440 × the share passed) and
`aria-label` in both `docs/parsing-tests-*.svg` files.

## License

Contributions are licensed under the [MIT License](LICENSE).
