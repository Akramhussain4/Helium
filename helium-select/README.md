# Helium Select

CSS selectors for Helium: `querySelector`, `querySelectorAll`, `matches` and `closest`.

```kotlin
val document = HTMLParser().parse(html)
val links = document.querySelectorAll("nav > a[href]:not(.external)")
```

A string that isn't a valid selector throws a `SelectorSyntaxException`.

It follows [Selectors Level 4](https://drafts.csswg.org/selectors-4/) (draft of 29 December 2026), the
[DOM](https://dom.spec.whatwg.org/) and the
[HTML Standard](https://html.spec.whatwg.org/multipage/semantics-other.html#pseudo-classes).

## Selectors that never match

These are valid, but depend on a user, a shown page, scripts or shadow trees, so they match nothing:

- `:hover`, `:active`, `:focus`, `:focus-visible`, `:focus-within`
- `:visited`, `:target`
- `:playing`, `:seeking`, `:buffering`, `:stalled`, `:volume-locked`
- `:popover-open`, `:modal`, `:fullscreen`, `:picture-in-picture`
- `:autofill`, `:-webkit-autofill`, `:user-valid`, `:user-invalid`
- `:state()`, `:host`, `:host()`, `:host-context()`, `:has-slotted`
- the pseudo-elements of [CSS Pseudo-Elements 4](https://drafts.csswg.org/css-pseudo-4/), such as `::before`
- `::backdrop`, `::part()`, `::slotted()`, and any name without arguments that starts with `::-webkit-`

Other pseudo-elements, such as `::cue` and `::view-transition`, are errors.

## Limits

- `:valid` and `:invalid` both skip an input whose value would have to be checked against a `pattern`, as a URL, or
  against a `step` with very many digits (more than 17, or a few less for dates and weeks). They also skip a form or
  fieldset if such inputs are its only problem.
- `:checked`, `:unchecked` and `:indeterminate` depend only on the tree as it is now. So does whether a required `select`
  or radio button is valid, and a form or fieldset with one in it. They can differ from a browser if the parser moved
  options or radio buttons or gave them a form later, or if you changed the tree. For example, if you insert an `option`
  before the one selected by default, the new one is `:checked`, but a browser keeps the old one.
- In a fragment, or an element that isn't in a document, IDs and classes are always case-sensitive, even if the page is in
  quirks mode.
- Brackets and functions can be nested up to 200 levels deep.

See the [third-party notices](THIRD_PARTY_NOTICES.md).
