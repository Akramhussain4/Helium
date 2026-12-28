# Security

## Parsing HTML you don't trust

- **Use a sanitizer.** Helium keeps scripts and event handlers.
- **Limit the input size.** The HTML spec makes some small inputs very slow or very large in memory. Examples:
  - `<select>` elements nested in templates (1,200 characters can fill a 1 GB heap)
  - many unclosed formatting elements with different attributes, such as `<b a><b b>`
  - form controls, options, IDs and misnested formatting elements in very deep markup
- **Use one scripting setting.** If you parse with `HTMLParser(scriptingEnabled = false)`, also pass
  `scriptingEnabled = false` to `innerHtml` and `outerHtml`. Otherwise text inside `<noscript>` can turn into real tags.

The next release adds limits on input length and depth. The parser throws an exception when the input goes over one.
They don't stop every input that uses too much memory.

```kotlin
val parser = HTMLParser(ParserLimits(maxInputLength = 100_000, maxDepth = 100))
```

## Reporting a problem

Report it [privately on GitHub](https://github.com/Akramhussain4/Helium/security/advisories/new), not in a public issue.
Include the input and the platform. Fixes go into the latest release only.

Please report input that:

- crashes the parser or makes it hang
- takes far more time or memory than the HTML spec requires
- gives a result that differs from the spec and could get past a sanitizer
