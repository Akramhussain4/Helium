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
import kotlin.test.assertSame

/**
 * The :has() tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef:
 * css/selectors/has-*.html, except the ones about specificity, pseudo-elements, focus, visited links, shadow trees and
 * crashes.
 */
class WptCssHasTest {

    @Test
    fun `has basic`() = runCases(18) {
        val page = wptPage("css/selectors/has-basic.html")
        val main = page.byId("main")
        val selected = listOf(
            ":has(#a)" to "",
            ":has(.ancestor)" to "a",
            ":has(.target)" to "a b f h",
            ":has(.descendant)" to "a b c f h j",
            ".parent:has(.target)" to "b f h",
            ":has(.sibling ~ .target)" to "a b",
            ".parent:has(.sibling ~ .target)" to "b",
            ":has(:is(.target ~ .sibling .descendant))" to "a h j",
            ".parent:has(:is(.target ~ .sibling .descendant))" to "h",
            ".sibling:has(.descendant) ~ .target" to "e",
            ":has(> .parent)" to "a",
            ":has(> .target)" to "b f h",
            ":has(> .parent, > .target)" to "a b f h",
            ":has(+ #h)" to "f",
            ".parent:has(~ #h)" to "b f"
        )
        for ((selector, ids) in selected) case(selector) { main.assertSelectsSorted(selector, ids) }
        case("querySelector") {
            assertSame(page.byId("c"), main.querySelector(".sibling:has(.descendant)"))
        }
        case("closest") {
            assertSame(page.byId("h"), page.byId("k").closest(".ancestor:has(.descendant)"))
        }
        case("matches") {
            page.assertMatches(":has(.target ~ .sibling .descendant)", "h")
        }
    }

    @Test
    fun `has with relative argument`() = runCases(35) {
        val main = wptPage("css/selectors/has-relative-argument.html").byId("main")
        val selected = listOf(
            ".x:has(.a)" to "d02 d06 d07 d09 d12",
            ".x:has(.a > .b)" to "d09",
            ".x:has(.a .b)" to "d09 d12",
            ".x:has(.a + .b)" to "d12",
            ".x:has(.a ~ .b)" to "d02 d12",
            ".x:has(> .a)" to "d02 d07 d09 d12",
            ".x:has(> .a > .b)" to "d09",
            ".x:has(> .a .b)" to "d09 d12",
            ".x:has(> .a + .b)" to "d12",
            ".x:has(> .a ~ .b)" to "d02 d12",
            ".x:has(+ .a)" to "d19 d21 d24 d28 d32 d37 d40 d46",
            ".x:has(+ .a > .b)" to "d21",
            ".x:has(+ .a .b)" to "d21 d24",
            ".x:has(+ .a + .b)" to "d28 d32 d37",
            ".x:has(+ .a ~ .b)" to "d19 d21 d24 d28 d32 d37 d40",
            ".x:has(~ .a)" to "d18 d19 d21 d24 d28 d32 d37 d40 d46",
            ".x:has(~ .a > .b)" to "d18 d19 d21",
            ".x:has(~ .a .b)" to "d18 d19 d21 d24",
            ".x:has(~ .a + .b)" to "d18 d19 d21 d24 d28 d32 d37",
            ".x:has(~ .a + .b > .c)" to "d18 d19 d21 d24 d28",
            ".x:has(~ .a + .b .c)" to "d18 d19 d21 d24 d28 d32",
            ".x:has(.d .e)" to "d48 d49 d50",
            ".x:has(.d .e) .f" to "d54",
            ".x:has(> .d)" to "d49 d50",
            ".x:has(> .d) .f" to "d54",
            ".x:has(~ .d ~ .e)" to "d48 d55 d56",
            ".x:has(~ .d ~ .e) ~ .f" to "d60",
            ".x:has(+ .d ~ .e)" to "d55 d56",
            ".x:has(+ .d ~ .e) ~ .f" to "d60",
            ".y:has(> .g .h)" to "d63 d71",
            ".y:has(.g .h)" to "d63 d68 d71",
            ".y:has(> .g .h) .i" to "d67 d75",
            ".y:has(.g .h) .i" to "d67 d75",
            ".d .x:has(.e)" to "d51 d52",
            ".d ~ .x:has(~ .e)" to "d57 d58"
        )
        for ((selector, ids) in selected) case(selector) { main.assertSelectsSorted(selector, ids) }
    }

    @Test
    fun `has with scope in its argument`() = runCases(13) {
        val page = wptPage("css/selectors/has-argument-with-explicit-scope.html")

        fun selects(scope: String, selector: String, ids: String) = case("$selector on $scope") {
            page.byId(scope).assertSelectsSorted(selector, ids)
        }

        fun selectsTheSame(scope: String, first: String, second: String) = case("$first and $second on $scope") {
            assertEquals(
                page.byId(scope).querySelectorAll(first).ids().sorted(),
                page.byId(scope).querySelectorAll(second).ids().sorted()
            )
        }

        selects("scope1", ":has(:scope)", "")
        selects("scope1", ":has(:scope .c)", "")
        selects("scope1", ":has(.a :scope)", "")
        selects("scope1", ".a:has(:scope) .c", "d02 d03")
        selectsTheSame("scope1", ".a:has(:scope) .c", ":is(.a :scope .c)")
        selects("scope2", ".a:has(:scope) .c", "")
        selectsTheSame("scope2", ".a:has(:scope) .c", ":is(.a :scope .c)")
        selects("scope1", ".c:has(:is(:scope .d))", "d02 d03")
        selectsTheSame("scope1", ".c:has(:is(:scope .d))", ":scope .c:has(.d)")
        selectsTheSame("scope1", ".c:has(:is(:scope .d))", ".c:has(.d)")
        selects("scope2", ".c:has(:is(:scope .d))", "")
        selectsTheSame("scope2", ".c:has(:is(:scope .d))", ":scope .c:has(.d)")
        selectsTheSame("scope2", ".c:has(:is(:scope .d))", ".c:has(.d)")
    }

    @Test
    fun `has on elements outside of a document`() = runCases(12) {
        fun matches(element: TreeNode, selector: String, expected: Boolean) = case(selector) {
            assertEquals(expected, element.matches(selector))
        }

        val subject = TreeNode.createElement("subject")
        subject.setInnerHtml("<child></child>")
        matches(subject, ":has(child)", true)
        matches(subject, ":has(> child)", true)
        subject.setInnerHtml("<child><descendant></descendant></child>")
        matches(subject, ":has(descendant)", true)
        matches(subject, ":has(> descendant)", false)
        subject.setInnerHtml("<child></child><direct_sibling></direct_sibling><indirect_sibling></indirect_sibling>")
        matches(subject.firstChild!!, ":has(~ direct_sibling)", true)
        matches(subject.firstChild!!, ":has(+ direct_sibling)", true)
        matches(subject.firstChild!!, ":has(~ indirect_sibling)", true)
        matches(subject.firstChild!!, ":has(+ indirect_sibling)", false)
        matches(subject, ":has(*)", true)
        matches(subject, ":has(> *)", true)
        matches(subject, ":has(~ *)", false)
        matches(subject, ":has(+ *)", false)
    }

    @Test
    fun `has where`() = runCases(1) {
        val page = wptPage("css/selectors/has-where-computed.html")
        case("getComputedStyle()") {
            val baz = page.querySelector(".baz")
            assertSame(baz, page.querySelectorAll("div.foo:has(div:where(.bar)) div:where(.baz)").single())
        }
    }

    @Test
    fun `has checked input that is not displayed`() = runCases(1) {
        val page = wptPage("css/selectors/has-display-none-checked.html")
        case("checked") {
            page.assertMatches("body:not(:has(input:checked)) #pass", "pass")
            page.byId("on").setAttribute("checked", "")
            page.assertMatches("body:has(input:checked) #fail", "fail")
            page.assertNotMatches("body:not(:has(input:checked)) #pass", "pass")
        }
    }

    // The elements are the ones that the selector could match, in tree order.
    @Test
    fun `style sharing`() = runCases(7) {
        fun matches(page: String, selector: String, candidates: String, vararg expected: Boolean) = case(page) {
            val elements = wptPage("css/selectors/$page").querySelectorAll(candidates)
            assertEquals(expected.toList(), elements.map { it.matches(selector) })
        }

        matches("has-style-sharing-001.html", ":has(> span)", "div", true, false)
        matches("has-style-sharing-002.html", ":has(> span)", "div", false, true)
        matches("has-style-sharing-003.html", ":has(> .a) .b", ".b", true, false)
        matches("has-style-sharing-004.html", ":has(> .a) .b", ".b", false, true)
        matches("has-style-sharing-005.html", ":has(> .a) .b .c", ".c", true, false)
        matches("has-style-sharing-006.html", ":has(> .a) .b .c", ".c", false, true)
        matches("has-style-sharing-007.html", ".special.cousin:not(:has(span))", ".cousin", false, false, true)
    }
}
