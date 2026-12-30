# Try Helium

A tiny browser for Wikipedia. [Helium](../README.md) parses each page and Compose Multiplatform draws it, without a web view.

- [ParsedPage.kt](src/commonMain/kotlin/com/theakram/helium/demo/html/ParsedPage.kt) parses the HTML with Helium.
- [PageReader.kt](src/commonMain/kotlin/com/theakram/helium/demo/html/PageReader.kt) finds the headings, text, lists, tables and images in the tree.
- [PageView.kt](src/commonMain/kotlin/com/theakram/helium/demo/ui/page/PageView.kt) draws them.

They are common Kotlin code, so they aren't tied to the web.

The demo has no CSS, so every page is drawn the same plain way, including things that Wikipedia hides or puts at the side. Images
of 30 pixels or less are left out.

## Running it

From the root of the repository:

```shell
./gradlew -p demo wasmJsBrowserDevelopmentRun  # in a browser
./gradlew -p demo run                          # as a desktop app
./gradlew -p demo jvmTest                      # the tests
```

It uses the Helium release in [libs.versions.toml](gradle/libs.versions.toml), not the code in this repository.

## Privacy

Articles, images and suggestions come straight from Wikipedia. HTML that you type isn't uploaded. For emoji and for scripts that
the demo's fonts don't have, Compose downloads the parts of a font it needs from Google Fonts.

## Content

Wikipedia's text is under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Its images have their own licenses, which
are on the page of each article on Wikipedia.

## Fonts

Inter and JetBrains Mono, under the [SIL Open Font License](FONT_LICENSES.txt).
