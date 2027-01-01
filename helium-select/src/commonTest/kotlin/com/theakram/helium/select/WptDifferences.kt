/*
 * MIT License
 *
 * Copyright (c) 2023-2026 Mohammed Akram Hussain
 * Website: https://theakram.com
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.theakram.helium.select

/**
 * The web-platform-tests cases that fail, and why: the specs say something else, or Helium lacks what they test.
 */
internal val wptDifferences: Map<String, String> = buildMap {
    fun differ(reason: String, vararg cases: String) = cases.forEach { put(it, reason) }

    val emptyTests = listOf(
        "matching empty p elements: #pseudo-empty p:empty",
        "matching all empty elements: #pseudo-empty :empty"
    )
    differ(
        "https://drafts.csswg.org/selectors-4/#the-empty-pseudo: whitespace doesn't stop :empty from matching",
        "selectors-empty-001", "css3-modsel-151.xml: address:empty", "css3-modsel-d1b.xml",
        *listOf("Document", "Detached Element", "Fragment", "In-document Element").flatMap { type ->
            emptyTests.map { "$type.querySelectorAll: :empty pseudo-class selector, $it" }
        }.toTypedArray()
    )
    differ(
        "https://drafts.csswg.org/selectors-4/#the-lang-pseudo: only well-formed tags and ranges match",
        "lang-023", "css3-modsel-22.xml: li:lang(en-GB)",
        ":lang(fr-x)", ":lang(fr)", ":lang(cocoa-1)", ":lang(cocoa-a)", ":lang(en-x)", ":lang(zh-x)"
    )
    differ(
        "https://drafts.csswg.org/selectors-4/#the-lang-pseudo: the canonical form of art-lojban is jbo",
        "lang-024"
    )
    differ(
        "https://drafts.csswg.org/css-syntax-3/#non-ascii-ident-code-point: these spaces can't be in a name",
        "\u2003 should match with #\u2003", "\u00A0 should match with #\u00A0"
    )
    differ(
        "https://drafts.csswg.org/selectors-4/#pseudo-element-states: user action pseudo-classes can follow any " +
            "pseudo-element",
        "\"::slotted(foo):hover\" should be an invalid selector",
        "\"::slotted(foo):focus\" should be an invalid selector"
    )
    differ(
        "https://drafts.csswg.org/css-pseudo-4/#element-backed: every pseudo-class can follow ::part()",
        "\"::part(foo):has(li)\" should be an invalid selector"
    )
    differ(
        "https://drafts.csswg.org/selectors-4/#the-scope-pseudo: `:scope > div` matches the children of a fragment",
        "should not match in document fragment"
    )
    differ(
        "https://html.spec.whatwg.org/multipage/semantics-other.html#selector-optional: the required attribute " +
            "doesn't apply to hidden inputs",
        "required-optional-hidden"
    )
    differ(
        "A pattern attribute is a JavaScript regular expression, which Helium doesn't run",
        "#patternConstraints :valid is text8", "#patternConstraints :invalid is text7",
        "#patternConstraints :valid is text7 text8", "#patternConstraints :valid is text7",
        "#patternConstraints :invalid is text8"
    )
}
