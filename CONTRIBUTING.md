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

CI runs the JVM tests and checks the public API:

```shell
./gradlew jvmTest checkKotlinAbi
```

Before opening a pull request, also run the other targets your machine can:

```shell
./gradlew jsNodeTest wasmJsNodeTest compileTestKotlinLinuxX64
```

- Add a test that fails without your change.
- Don't put commas in test names: Kotlin/Native rejects them, and the JVM tests don't notice.
- The tests keep lists of known differences from the conformance suites, each with its reason. If your change makes one
  pass, remove its entry. Adding an entry needs a quote from the spec that shows why the suite is wrong.
- If you change the public API on purpose, run `./gradlew updateKotlinAbi` and commit the updated dump.

Contributions are licensed under the [MIT License](LICENSE).
