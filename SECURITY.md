# Security

## Parsing HTML you don't trust

- **Use a sanitizer.** Helium keeps scripts and event handlers.
- **Set limits.** The HTML spec makes some small inputs very slow or very large in memory. Examples:
  - `<select>` elements nested in templates (1,200 characters can fill a 1 GB heap)
  - many unclosed formatting elements with different attributes, such as `<b a><b b>`
  - form controls, options, IDs and misnested formatting elements in very deep markup
- **Use one scripting setting.** If you parse with `HTMLParser(scriptingEnabled = false)`, also pass
  `scriptingEnabled = false` to `innerHtml` and `outerHtml`. Otherwise text inside `<noscript>` can turn into real tags.

The next release adds limits. The parser throws an exception when the input goes over one.

```kotlin
val parser = HTMLParser(ParserLimits(maxInputLength = 100_000, maxDepth = 100, maxNodes = 200_000))
```

Set all three, because each stops something else:

- `maxNodes` keeps the tree from filling the memory. 200,000 nodes take up to about 100 MB on the JVM.
- `maxDepth` stops very deep trees, which can overflow the stack in code that goes through them recursively.
- `maxInputLength` limits the parsing time. The slowest input we know of still takes about 20 seconds with these
  limits. It has many form controls whose `form` attribute names an ID that many elements share.

## Reporting a problem

Report it [privately on GitHub](https://github.com/Akramhussain4/Helium/security/advisories/new), not in a public issue.
Include the input and the platform. Fixes go into the latest release only.

Please report input that:

- crashes the parser or makes it hang
- takes far more time or memory than the HTML spec requires, or than this page says it does within the limits
- gets past a limit
- gives a result that differs from the spec and could get past a sanitizer
