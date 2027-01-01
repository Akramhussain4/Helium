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

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * web-platform-tests css/selectors/parsing at commit dba3b9d1682d330b2843515602966e70614b38ef
 *
 * There is no CSSOM here, so these only check which selectors are valid and not how they serialize.
 */
internal class WptCssParsingTest {

    private fun checkParsing(
        expectedCount: Int,
        valid: List<String> = emptyList(),
        invalid: List<String> = emptyList()
    ) = runCases(expectedCount) {
        for (selector in valid) case("\"$selector\" should be a valid selector") { assertValid(selector) }
        for (selector in invalid) case("\"$selector\" should be an invalid selector") { assertInvalid(selector) }
    }

    // parse-anplusb.html
    @Test
    fun `an plus b`() {
        val valid = listOf(
            "(1n+0)",
            "(n+0)",
            "(n)",
            "(-n+0)",
            "(-n)",
            "(N)",
            "(+n+3)",
            "( +n + 7 )",
            "(  N- 123)",
            "(n- 10)",
            "(-n\n- 1)",
            "( 23n\n\n+\n\n123 )"
        )
        val invalid = listOf(
            "(n- 1 2)",
            "(n-b1)",
            "(n-+1)",
            "(n-1n)",
            "(-n -b1)",
            "(-1n- b1)",
            "(-n-13b1)",
            "(-n-+1)",
            "(-n+n)",
            "(+ 1n)",
            "(  n +12 3)",
            "(  12 n )",
            "(+12n-0+1)",
            "(+12N -- 1)",
            "(+12 N )",
            "(+ n + 7)"
        )
        val pseudoClasses = listOf(":nth-child", ":nth-last-child", ":nth-of-type", ":nth-last-of-type")
        checkParsing(
            expectedCount = 112,
            valid = pseudoClasses.flatMap { name -> valid.map { name + it } },
            invalid = pseudoClasses.flatMap { name -> invalid.map { name + it } }
        )
    }

    // The last subtest of parse-has-disallow-nesting-has-inside-has.html
    @Test
    fun `has nested in a forgiving list in has never matches`() {
        val page = wptPage("css/selectors/parsing/parse-has-disallow-nesting-has-inside-has.html")
        val html = page.documentElement
        assertFalse(html.matches(":has(:is(:has(*)))"))
        assertFalse(html.matches(":has(:where(:has(*)))"))
        assertTrue(html.matches(":has(:is(:has(*), script))"))
        assertTrue(html.matches(":has(:where(:has(*), script))"))
    }

    // invalid-pseudos.html
    @Test
    fun `invalid pseudos`() = checkParsing(
        expectedCount = 12,
        invalid = listOf(
            ":-internal-animating-full-screen-transition",
            ":-internal-fullscreen-document",
            ":-internal-html-document",
            ":-internal-media-document",
            ":-khtml-drag",
            ":-webkit-animating-full-screen-transition",
            ":-webkit-full-page-media",
            ":-webkit-full-screen-ancestor",
            ":-webkit-full-screen-controls-hidden",
            ":-webkit-full-screen-document",
            "::-apple-attachment-controls-container",
            "::-internal-loading-auto-fill-button"
        )
    )

    // parse-attribute.html
    @Test
    fun `attribute`() = checkParsing(
        expectedCount = 16,
        valid = listOf(
            "[att]",
            "[att=val]",
            "[att~=val]",
            "[att|=val]",
            "h1[title]",
            "span[class='example']",
            "a[hreflang=fr]",
            "a[hreflang|='en']",
            "[att^=val]",
            "[att\$=val]",
            "[att*=val]",
            "object[type^=\"image/\"]",
            "a[href\$=\".html\"]",
            "p[title*=\"hello\"]",
            "[*|att]",
            "[|att]"
        )
    )

    // parse-child.html
    @Test
    fun `child`() = checkParsing(
        expectedCount = 2,
        valid = listOf(
            "body > p",
            "div ol>li p"
        )
    )

    // parse-class.html
    @Test
    fun `class`() = checkParsing(
        expectedCount = 4,
        valid = listOf(
            "*.pastoral",
            ".pastoral",
            "h1.pastoral",
            "p.pastoral.marine"
        )
    )

    // parse-descendant.html
    @Test
    fun `descendant`() = checkParsing(
        expectedCount = 3,
        valid = listOf(
            "h1 em",
            "div * p",
            "div p *[href]"
        )
    )

    // parse-focus-visible.html
    @Test
    fun `focus visible`() = checkParsing(
        expectedCount = 3,
        valid = listOf(
            ":focus-visible",
            "a:focus-visible",
            ":focus:not(:focus-visible)"
        )
    )

    // parse-has-disallow-nesting-has-inside-has.html
    @Test
    fun `has disallow nesting has inside has`() = checkParsing(
        expectedCount = 1,
        invalid = listOf(
            ".a:has(.b:has(.c))"
        )
    )

    // parse-has-forgiving-selector.html
    @Test
    fun `has forgiving selector`() = checkParsing(
        expectedCount = 3,
        valid = listOf(
            ":has(:is(:has(*)))",
            ":has(:where(:has(*)))",
            ":has(:is(.a, 123))"
        )
    )

    // parse-has.html
    @Test
    fun `has`() = checkParsing(
        expectedCount = 29,
        valid = listOf(
            ":has(a)",
            ":has(#a)",
            ":has(.a)",
            ":has([a])",
            ":has([a=\"b\"])",
            ":has([a|=\"b\"])",
            ":has(:hover)",
            "*:has(.a)",
            ".a:has(.b)",
            ".a:has(> .b)",
            ".a:has(~ .b)",
            ".a:has(+ .b)",
            ".a:has(.b) .c",
            ".a .b:has(.c)",
            ".a .b:has(.c .d)",
            ".a .b:has(.c .d) .e",
            ".a:has(.b:is(.c .d))",
            ".a:is(.b:has(.c) .d)",
            ".a:not(:has(.b))",
            ".a:has(:not(.b))",
            ".a:has(.b):has(.c)",
            "*|*:has(*)",
            ":has(*|*)"
        ),
        invalid = listOf(
            ":has",
            ".a:has",
            ".a:has b",
            ":has()",
            ":has(123)",
            ":has(.a, 123)"
        )
    )

    // parse-heading.html
    @Test
    fun `heading`() = checkParsing(
        expectedCount = 28,
        valid = listOf(
            ":heading",
            ":heading(2)",
            ":heading(99999)",
            ":heading(0)",
            ":heading(0, 1, 2)",
            ":heading(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)",
            ":heading(-1)",
            "h1:heading",
            "h1:heading(1)",
            "h1:heading(2)"
        ),
        invalid = listOf(
            ":heading()",
            ":heading(1.0)",
            ":heading(1.4)",
            ":heading(n)",
            ":heading(odd)",
            ":heading(even)",
            ":heading(2n)",
            ":heading(2n+1)",
            ":heading(2n+2)",
            ":heading(-n+3)",
            ":heading(2n, 3n)",
            ":heading(2, 3n)",
            ":heading(2 of .foo)",
            ":heading(2n of .foo)",
            ":heading(calc(1))",
            ":heading(max(1, 2))",
            ":heading(min(1, 2)",
            ":heading(var(--level))"
        )
    )

    // parse-id.html
    @Test
    fun `id`() = checkParsing(
        expectedCount = 3,
        valid = listOf(
            "h1#chapter1",
            "#chapter1",
            "*#z98y"
        )
    )

    // parse-is-where.html
    @Test
    fun `is where`() = checkParsing(
        expectedCount = 45,
        valid = listOf(
            ":is(div )",
            ":where(div )",
            ":is(div + bar, div ~ .baz)",
            ":where(div + bar, div ~ .baz)",
            ":is(:is(div))",
            ":where(:is(div))",
            ":is(:where(div))",
            ":where(:where(div))",
            ":host(:is(div))",
            ":host(:where(div))",
            ":host(:is(div ))",
            ":host(:where(div ))",
            ":host(:is(div .foo))",
            ":host(:where(div .foo))",
            ":is(:hover, :active)",
            ":where(:hover, :active)",
            ":is(div):hover",
            ":where(div):hover",
            ":is(div)::before",
            ":where(div)::before",
            ":is(::before)",
            ":where(::before)",
            ":is(div) + bar",
            ":where(div) + bar",
            "::part(foo):is(:hover)",
            "::part(foo):where(:hover)",
            "::part(foo):is([attr='value'])",
            "::part(foo):where([attr='value'])",
            ":not(:is(div))",
            ":not(:where(div))",
            ":not(:is(div .foo))",
            ":not(:where(div .foo))",
            ":is(,,,)",
            ":where(,,,)",
            ":host(:is(,,,))",
            ":host(:where(,,,))",
            ":host(:is(.a, .b+.c, .d))",
            ":host(:where(.a, .b+.c, .d))",
            ":is(::before:HOVER, .a)",
            ":where(::before:HOVER, .a)",
            ":has(:is(:has(.a+.b)))",
            ":has(:where(:has(.a+.b)))",
            ":is(::before:HOVER  )",
            ":where(::before:HOVER  )"
        ),
        invalid = listOf(
            ":is(# C4єанйтж╕/┘ГЁжЮХєа▓┐ЁЭБМєаСеЁЭЖА%=[ямм0)"
        )
    )

    // parse-is.html
    @Test
    fun `is`() = checkParsing(
        expectedCount = 6,
        valid = listOf(
            ":is(ul,ol,.list) > [hidden]",
            ":is(:hover,:focus)",
            "a:is(:not(:hover))",
            ":is(#a)",
            ".a.b ~ :is(.c.d ~ .e.f)",
            ".a.b ~ .c.d:is(span.e + .f, .g.h > .i.j .k)"
        )
    )

    // parse-not.html
    @Test
    fun `not`() = checkParsing(
        expectedCount = 26,
        valid = listOf(
            "button:not([disabled])",
            "*:not(foo)",
            ":not(:link):not(:visited)",
            "*|*:not(*)",
            ":not(:hover)",
            ":not(*|*)",
            "foo:not(bar)",
            ":not(:not(foo))",
            ":not(.a .b)",
            ":not(.a + .b)",
            ":not(.a .b ~ c)",
            ":not(span.a, div.b)",
            ":not(.a .b ~ c, .d .e)",
            ":not(:host)",
            ":not(:host(.a))",
            ":host(:not(.a))",
            ":not(:host(:not(.a)))",
            ":not([disabled][selected])",
            ":not([disabled],[selected])"
        ),
        invalid = listOf(
            ":not()",
            ":not(:not())",
            ":not(::before)",
            ":not(:unknownpseudo)",
            ":not(.a, :unknownpseudo)",
            ":not(:unknownpseudo, .a)",
            ":host(:not(.a .b))"
        )
    )

    // parse-part.html
    @Test
    fun `part`() = checkParsing(
        expectedCount = 32,
        valid = listOf(
            "::part(--foo)",
            "::part(bar)",
            "::part(--)",
            "::part(--0)",
            "::part(foo bar)",
            "::part(-foo bar)",
            "::part(foo):focus",
            "::part(foo):hover",
            "::part(foo):focus-within",
            "::part(foo)::before",
            "::part(foo)::after",
            "::part(foo)::placeholder",
            "::part(foo)::first-line",
            "::part(foo)::first-letter",
            "::part(foo)::file-selector-button",
            "::part(foo):is(:focus)",
            ":lang(en)::part(foo)",
            ":dir(ltr)::part(foo)",
            "::part(foo):lang(en)",
            "::part(foo):dir(ltr)",
            "::part(foo):disabled",
            "::part(foo):checked",
            "::part(foo):is(ul)",
            "::part(foo):is(nav ul)",
            "::part(foo):where(ul)",
            "::part(foo):where(nav ul)"
        ),
        invalid = listOf(
            ":part()",
            ":part(0)",
            ":part('foo')",
            ":part([foo])",
            "::part(foo) + ::part(bar)",
            "::part(foo):has(li)"
        )
    )

    // parse-sibling.html
    @Test
    fun `sibling`() = checkParsing(
        expectedCount = 3,
        valid = listOf(
            "math + p",
            "h1.opener + h2",
            "h1 ~ pre"
        )
    )

    // parse-slotted.html
    @Test
    fun `slotted`() = checkParsing(
        expectedCount = 19,
        valid = listOf(
            "::slotted(bar)",
            "::slotted([attr=\"foo\"])",
            "::slotted(*)",
            "::slotted(.class)",
            "::slotted(:not(foo))",
            "::slotted(:not(:nth-last-of-type(2)):not([slot=\"foo\"]))",
            "::slotted(:first-child)",
            "::slotted(:hover)",
            "::slotted(:has(:first-child:last-child))"
        ),
        invalid = listOf(
            "::slotted",
            "::slotted()",
            "::slotted(0)",
            ":slotted(foo)",
            "::slotted(foo):first-child",
            "::slotted(foo):hover",
            "::slotted(foo):focus",
            "::slotted(foo):lang(en)",
            "::slotted(foo):dir(ltr)",
            "::slotted(foo) + ::slotted(bar)"
        )
    )

    // parse-state.html
    @Test
    fun `state`() = checkParsing(
        expectedCount = 24,
        valid = listOf(
            ":state(--foo)",
            ":state(bar)",
            ":state(--)",
            ":state(--0)",
            ":host(:state(--foo))",
            "my-input[type=\"foo\"]:state(checked)",
            "my-input[type=\"foo\"]:state(--0)::before",
            "my-input[type=\"foo\"]:state(--0)::part(inner)",
            "my-input[type=\"foo\"]:state(--0)::part(inner):state(bar)",
            "::part(inner):state(bar)::before",
            "::part(inner):state(bar)::after"
        ),
        invalid = listOf(
            ":state",
            ":state(",
            ":state()",
            ":state(0)",
            ":state(0rem)",
            ":state(url())",
            ":state(foo(1))",
            ":state(:host)",
            "my-input::after:state(foo)",
            "::part(inner):state(bar)::before:state(foo)",
            "::part(inner):state(bar)::after:state(foo)",
            "my-input::first-letter:state(foo)",
            "::slotted(foo):state(foo)"
        )
    )

    // parse-universal.html
    @Test
    fun `universal`() = checkParsing(
        expectedCount = 3,
        valid = listOf(
            "*",
            "div :first-child",
            "div *:first-child"
        )
    )

    // parse-where.html
    @Test
    fun `where`() = checkParsing(
        expectedCount = 6,
        valid = listOf(
            ":where(ul,ol,.list) > [hidden]",
            ":where(:hover,:focus)",
            "a:where(:not(:hover))",
            ":where(#a)",
            ".a.b ~ :where(.c.d ~ .e.f)",
            ".a.b ~ .c.d:where(span.e + .f, .g.h > .i.j .k)"
        )
    )
}
