# Helium

[![Maven Central](https://img.shields.io/maven-central/v/com.theakram/helium)](https://central.sonatype.com/artifact/com.theakram/helium)
[![CI](https://github.com/Akramhussain4/Helium/actions/workflows/ci.yml/badge.svg)](https://github.com/Akramhussain4/Helium/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

An HTML parser for Kotlin Multiplatform. It reads HTML the way browsers do. It has no dependencies.

[Try it in your browser](https://akramhussain4.github.io/Helium/). The [demo](demo) reads Wikipedia with Helium and draws it with Compose.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/parsing-tests-dark.svg">
  <img alt="Share of 1,931 browser HTML parsing tests passed: Helium 100%, jsoup 98.6%, Validator.nu 95.1%, Ksoup 78.9%" src="docs/parsing-tests-light.svg" width="720">
</picture>

[How we measured this](CONTRIBUTING.md#parser-comparison)

## Install

```kotlin
implementation("com.theakram:helium:0.2.0")
```

Works on Android, JVM (Java 11+), iOS, macOS, tvOS, watchOS, Linux, Windows, JavaScript and WebAssembly.
Apple platforms need ARM.

## Use

```kotlin
val parser = HTMLParser()

// Parse a page
val document = parser.parse("<p class=greeting>Hi <b>there</b>")

// Find an element
val paragraph = document.findChildElement("html")?.findChildElement("body")?.findChildElement("p")

// Read it
paragraph?.getAttribute("class") // greeting
paragraph?.outerHtml()           // <p class="greeting">Hi <b>there</b></p>
```

## Good to know

- Helium is not a sanitizer. See [SECURITY.md](SECURITY.md) before you parse HTML you do not trust.
- It has no CSS selectors.
- The API may change before 1.0.

## License

[MIT](LICENSE). See also the [third-party notices](THIRD_PARTY_NOTICES.md).
