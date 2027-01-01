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

import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The :is(), :where() and :not() tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef:
 * css/selectors/is-*.html, not-*.html, query/ and forgiving-selector-list-comma-in-block.html.
 */
class WptCssIsWhereNotTest {

    @Test
    fun `is and where`() = runCases(15) {
        val main = wptPage("css/selectors/is-where-basic.html").byId("main")
        val selected = listOf(
            ":is()" to "",
            ":is(#a)" to "a",
            ":is(#a, #f)" to "a f",
            ":is(#a, #c) :where(#a #d, #c #f)" to "d f",
            "#c > :is(#c > #f)" to "f",
            "#c > :is(#b > #f)" to "",
            "#a div:is(#d)" to "d",
            ":is(div) > div" to "d e f",
            ":is(*) > div" to "a b c d e f",
            ":is(*) div" to "a b c d e f",
            "div > :where(#e, #f)" to "e f",
            "div > :where(*)" to "d e f",
            ":is(*) > :where(*)" to "a b c d e f",
            ":is(#a + #b) + :is(#c)" to "c",
            ":is(#a, #b) + div" to "b c"
        )
        for ((selector, ids) in selected) case(selector) { main.assertSelectsSorted(selector, ids) }
    }

    @Test
    fun `is and where inside not`() = runCases(18) {
        val main = wptPage("css/selectors/is-where-not.html").byId("main")
        val selected = listOf(
            ":not(:is(#a))" to "b c d e f",
            ":not(:where(#b))" to "a c d e f",
            ":not(:where(:root #c))" to "a b d e f",
            ":not(:is(#a, #b))" to "c d e f",
            ":not(:is(#b div))" to "a b c d f",
            ":not(:is(#a div, div + div))" to "a e f",
            ":not(:is(span))" to "a b c d e f",
            ":not(:is(div))" to "",
            ":not(:is(*|div))" to "",
            ":not(:is(*|*))" to "",
            ":not(:is(*))" to "",
            ":not(:is(svg|div))" to "a b c d e f",
            ":not(:is(:not(div)))" to "a b c d e f",
            ":not(:is(span, b, i))" to "a b c d e f",
            ":not(:is(span, b, i, div))" to "",
            ":not(:is(#b ~ div div, * + #c))" to "a b d e",
            ":not(:is(div > :not(#e)))" to "a b c e",
            ":not(:is(div > :not(:where(#e, #f))))" to "a b c e f"
        )
        for ((selector, ids) in selected) case(selector) { main.assertSelectsSorted(selector, ids) }
    }

    @Test
    fun `not with complex selectors`() = runCases(20) {
        val main = wptPage("css/selectors/not-complex.html").byId("main")
        val selected = listOf(
            ":not(#a)" to "b c d e f",
            ":not(#a #d)" to "a b c e f",
            ":not(#b div)" to "a b c d f",
            ":not(div div)" to "a b c",
            ":not(div + div)" to "a d e f",
            ":not(main > div)" to "d e f",
            ":not(#a, #b)" to "c d e f",
            ":not(#f, main > div)" to "d e",
            ":not(div + div + div, div + div > div)" to "a b d",
            ":not(div:nth-child(1))" to "b c",
            ":not(:not(div))" to "a b c d e f",
            ":not(:not(:not(div)))" to "",
            ":not(div, span)" to "",
            ":not(span, p)" to "a b c d e f",
            ":not(#unknown, .unknown)" to "a b c d e f",
            ":not(#unknown > div, span)" to "a b c d e f",
            ":not(#unknown ~ div, span)" to "a b c d e f",
            ":not(:hover div)" to "a b c d e f",
            ":not(:link div)" to "a b c d e f",
            ":not(:visited div)" to "a b c d e f"
        )
        for ((selector, ids) in selected) case(selector) { main.assertSelectsSorted(selector, ids) }
    }

    @Test
    fun `query with is`() = runCases(6) {
        val page = wptPage("css/selectors/query/query-is.html")
        val selected = listOf(
            ".a :is(.b, .c)" to "b1 c1 d b2 b3",
            ".a :is(.c#d, .e)" to "d e1",
            ".a :is(.e+.f, .g>.b, .h)" to "f1 b2 h1",
            ".a+:is(.b+.f, :is(.c>.e, .g))" to "e2",
            ".a :is(:where(:where(.b ~ .c)))" to "c1 d",
            ".b + :is(.c + .c + .c, .b + .c:not(span), .b + .c + .e) ~ .h" to "h1"
        )
        for ((selector, ids) in selected) case(selector) { page.assertSelects(selector, ids) }
    }

    @Test
    fun `query with where`() = runCases(6) {
        val page = wptPage("css/selectors/query/query-where.html")
        val selected = listOf(
            ".a :where(.b, .c)" to "b1 c1 d b2 b3",
            ".a :where(.c#d, .e)" to "d e1",
            ".a :where(.e+.f, .g>.b, .h)" to "f1 b2 h1",
            ".a+:where(.b+.f, :where(.c>.e, .g))" to "e2",
            ".a :where(:is(:is(.b ~ .c)))" to "c1 d",
            ".b + :where(.c + .c + .c, .b + .c:not(span), .b + .c + .e) ~ .h" to "h1"
        )
        for ((selector, ids) in selected) case(selector) { page.assertSelects(selector, ids) }
    }

    @Test
    fun `is with pseudo classes`() = runCases(1) {
        val page = wptPage("css/selectors/is-where-pseudo-classes.html")
        case(":is() combined with pseudo-classes") {
            page.assertSelects(":is(main :where(main #a), #c:nth-child(odd), #d):is(:enabled)", "a c")
            page.assertSelects("button:is(:nth-child(even), span #e):is(:enabled, :where(:disabled))", "b d f")
        }
    }

    // The pseudo-elements themselves can't be seen with this API.
    @Test
    fun `is before a pseudo element`() = runCases(1) {
        case("is-where-pseudo-elements") {
            assertValid(":is(#a, #c) + :is(main :is(#b, #d))::before")
            assertValid(":is(#d + div, #d ~ #h)::after")
            assertValid(":is(main > #a, #b)::first-letter")
            assertValid(":is(:where(main > div + #g, #k + #l))::first-line")
        }
    }

    @Test
    fun `invalid selectors inside is and where`() = runCases(1) {
        val page = wptPage("css/selectors/is-where-error-recovery.html")
        case("error recovery") {
            for (pseudo in listOf("is", "where")) {
                assertNull(page.querySelector(":$pseudo(:total-nonsense)"))
                for (mixed in listOf(
                    ":$pseudo(:total-nonsense, #test-div)",
                    ":$pseudo(:total-nonsense and-more-stuff, #test-div)",
                    ":$pseudo(weird-token || and-more-stuff, #test-div)"
                )) {
                    assertSame(page.byId("test-div"), page.querySelector(mixed), mixed)
                }
            }
        }
    }

    // The 19th subtest sets a style sheet.
    @Test
    fun `comma inside an invalid selector`() = runCases(18) {
        val page = wptPage("css/selectors/forgiving-selector-list-comma-in-block.html")
        val target = page.byId("target")
        for (pseudo in listOf("is", "where")) {
            for (invalid in listOf(
                ":unknown-pseudo(1, .b, .c)",
                ":unknown-pseudo(.b, .c, .b)",
                ":unknown-pseudo(.b, .c) .b",
                ".x[a, .b, .c]"
            )) {
                val selector = ":$pseudo($invalid)"
                case("$selector with matches") { assertFalse(target.matches(selector)) }
                case("$selector with querySelector") {
                    assertNull(page.byId("container").querySelector(selector))
                }
            }
            case(":$pseudo() with a valid selector after the invalid one") {
                assertTrue(target.matches(":$pseudo(:unknown-pseudo(1, .x), .b)"))
            }
        }
    }

    // The 12 subtests with a style rule use the same selectors and trees as the ones that match.
    @Test
    fun `backtracking in nested is`() = runCases(24) {
        val container = wptPage("css/selectors/is-nested-adjacent-backtracking.html").byId("container")

        fun buildSelector(depth: Int): String {
            var selector = "a + b + b + b ~ *"
            repeat(depth - 1) { selector = "a:is($selector) + b + b + b ~ *" }
            return selector.dropLast(1) + "x"
        }

        fun buildTree(groups: Int): TreeNode {
            container.setInnerHtml("<a></a><b></b><b></b><b></b>".repeat(groups) + "<x></x>")
            return container.lastChild!!
        }

        for (depth in 1..12) {
            val selector = buildSelector(depth)
            case("$depth levels and $depth groups") { assertTrue(buildTree(depth).matches(selector)) }
            case("$depth levels and ${depth - 1} groups") { assertFalse(buildTree(depth - 1).matches(selector)) }
        }
    }

    @Test
    fun `not link and not visited`() = runCases(1) {
        val page = wptPage("css/selectors/not-links.html")
        case("not-links") {
            val spans = page.body.elementsNamed("span")
            assertEquals(3, spans.size)
            assertEquals(spans, page.querySelectorAll("div *:not(:link):not(:visited)"))
        }
    }
}
