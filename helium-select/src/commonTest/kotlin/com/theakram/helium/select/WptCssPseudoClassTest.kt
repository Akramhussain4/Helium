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
 * Tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef in css/selectors/ and
 * css/selectors/selectors-4/ for pseudo-classes, pseudo-elements and namespaces.
 *
 * Form control values and states that their scripts set are set with the attributes here.
 */
class WptCssPseudoClassTest {

    @Test
    fun heading() = runCases(182) {
        val page = wptPage("css/selectors/heading.html")
        val levels = listOf(
            "1" to listOf(1),
            "2" to listOf(2),
            "3" to listOf(3),
            "4" to listOf(4),
            "5" to listOf(5),
            "6" to listOf(6),
            "7" to emptyList<Int>(),
            "8" to emptyList<Int>(),
            "9" to emptyList<Int>(),
            "0" to emptyList<Int>(),
            "0, 1, 2" to listOf(1, 2),
            "6, 7" to listOf(6)
        )
        for (element in page.querySelectorAll("[data-expect-match]")) {
            val level = element.getAttribute("data-expect-match")!!.toIntOrNull()
            case("$element :heading") { assertEquals(level != null, element.matches(":heading")) }
            for ((argument, expected) in levels) case("$element :heading($argument)") {
                assertEquals(level in expected, element.matches(":heading($argument)"))
            }
        }
    }

    @Test
    fun `heading with a prefix`() = runCases(6) {
        for (level in 1..6) case("h:h$level") {
            val element = TreeNode.createElement("h$level", prefix = "h")
            assertTrue(element.matches(":heading($level)"))
            assertTrue(element.matches(":heading"))
        }
    }

    // The subtest for select needs a click.
    @Test
    fun open() = runCases(5) {
        val page = wptPage("css/selectors/open-pseudo.html")
        for (name in listOf("dialog", "details")) case("open-pseudo $name") {
            val element = page.elementsNamed(name).single()
            assertFalse(element.matches(":open"))
            page.assertNotMatches("$name:open + #after$name", "after$name")
            element.setAttribute("open", "")
            assertTrue(element.matches(":open"))
            page.assertMatches("$name:open + #after$name", "after$name")
        }
        case("details-open-pseudo-001") {
            val details = wptPage("css/selectors/selectors-4/details-open-pseudo-001.html").elementsNamed("details")
            assertTrue(details.single().matches(":open"))
        }
        case("details-open-pseudo-002") {
            val details = wptPage("css/selectors/selectors-4/details-open-pseudo-002.html").elementsNamed("details")
            details.single().setAttribute("open", "")
            assertTrue(details.single().matches(":open"))
        }
        case("details-open-pseudo-003") {
            val details = wptPage("css/selectors/selectors-4/details-open-pseudo-003.html").elementsNamed("details")
            details.single().removeAttribute("open")
            assertFalse(details.single().matches(":open"))
        }
    }

    @Test
    fun `placeholder shown`() = runCases(9) {
        val page = wptPage("css/selectors/placeholder-shown.html")
        for (i in listOf(2, 3, 4)) case("t$i") { page.assertMatches(":placeholder-shown + #t$i", "t$i") }
        for (i in listOf(1, 5, 6, 7)) case("t$i") { page.assertMatches(":not(:placeholder-shown) + #t$i", "t$i") }

        val emptied = wptPage("css/selectors/selector-placeholder-shown-emptify-placeholder.html")
        case("input:placeholder-shown should not be matched") {
            emptied.byId("myinput").setAttribute("placeholder", "")
            emptied.byId("myinput").setAttribute("value", "NO RED")
            emptied.assertNotMatches(":placeholder-shown", "myinput")
        }
        case("textarea:placeholder-shown should not be matched") {
            emptied.byId("mytextarea").setAttribute("placeholder", "")
            emptied.byId("mytextarea").setInnerHtml("No RED")
            emptied.assertNotMatches(":placeholder-shown", "mytextarea")
        }
    }

    @Test
    fun `changed input types`() = runCases(7) {
        fun span(name: String, type: String, selector: String, expected: Boolean) = case(name) {
            val page = wptPage("css/selectors/$name.html")
            page.elementsNamed("input").single().setAttribute("type", type)
            assertEquals(expected, page.elementsNamed("span").single().matches(selector))
        }

        span("selector-placeholder-shown-type-change-001", "", ":placeholder-shown + span", true)
        span("selector-placeholder-shown-type-change-002", "hidden", ":placeholder-shown + span", false)
        span("selector-placeholder-shown-type-change-003", "hidden", ":placeholder-shown + span", false)
        span("selector-read-write-type-change-001", "button", ":read-write + span", false)
        span("selector-read-write-type-change-002", "", ":read-write + span", true)
        span("selector-required-type-change-001", "button", ":required + span", false)
        span("selector-required-type-change-002", "", ":required + span", true)
    }

    @Test
    fun `required and optional`() = runCases(1) {
        case("selector-required") {
            val page = wptPage("css/selectors/selector-required.html")
            val (required, optional) = page.elementsNamed("input")
            assertEquals(listOf(required), page.querySelectorAll(":required"))
            assertEquals(listOf(optional), page.querySelectorAll(":optional"))
        }
    }

    @Test
    fun `enabled and disabled`() = runCases(4) {
        val container = wptPage("css/selectors/pseudo-enabled-disabled.html").byId("container")
        for ((selector, allowed) in listOf(
            ":enabled" to Regex(".*_enabled"),
            ":disabled" to Regex(".*_disabled"),
            ":not(:enabled)" to Regex(".*_disabled|incapable"),
            ":not(:disabled)" to Regex(".*_enabled|incapable")
        )) {
            case(selector) {
                for (id in container.querySelectorAll(selector).ids()) assertTrue(allowed.matches(id), id)
            }
        }
    }

    @Test
    fun `valid and invalid`() = runCases(5) {
        val page = wptPage("css/selectors/valid-invalid-pseudo.html")
        for ((selector, value) in listOf(
            "input:valid" to "1",
            "input:invalid" to "-1",
            "form:valid" to "1",
            "form:invalid" to "-1"
        )) {
            case(selector) {
                page.byId("input").setAttribute("value", value)
                page.assertSelects(selector, selector.substringBefore(':'))
            }
        }
        // What :user-valid and :user-invalid match after typing is left out.
        case("valid-invalid-form-fieldset") {
            val form = wptPage("css/selectors/valid-invalid-form-fieldset.html").elementsNamed("form").single()
            val input = form.querySelector("input[type=email]")!!
            val elements = listOf(form, form.querySelector("fieldset")!!, input)

            fun check(valid: Boolean) {
                for (element in elements) {
                    assertEquals(valid, element.matches(":valid"), "$element matches :valid")
                    assertEquals(!valid, element.matches(":invalid"), "$element matches :invalid")
                }
            }

            check(true)
            for (element in elements) assertFalse(element.matches(":user-valid") || element.matches(":user-invalid"))
            input.setAttribute("value", "user")
            check(false)
            input.setAttribute("value", "user@example.com")
            check(true)
        }
    }

    // The subtest about a shadow root is left out, and the lines about one in the last subtest too.
    @Test
    fun scope() = runCases(3) {
        val page = wptPage("css/selectors/scope-selector.html")
        val fragment = TreeNode.createDocumentFragment()
        fragment.appendChild(TreeNode.createElement("div"))
        case("should not match in document fragment") {
            assertEquals(emptyList(), fragment.querySelectorAll(":scope > div"))
        }
        case("querySelector() with \":scope\" should return the document element, if present in the subtree") {
            assertNull(fragment.querySelector(":scope"))
            assertEquals(emptyList(), fragment.querySelectorAll(":scope"))
            assertSame(page.documentElement, page.querySelector(":scope"))
            assertEquals(1, page.querySelectorAll(":scope").size)
        }
        case("scope-without-scoping") {
            val reftest = wptPage("css/selectors/scope-without-scoping.html")
            assertEquals(reftest.elementsNamed("div"), reftest.querySelectorAll(":scope > body > div"))
        }
    }

    // The first 2 of the 6 subtests for the -webkit- prefix are about style sheets.
    @Test
    fun `valid and invalid selectors`() = runCases(7) {
        case("selector-after-font-family") { assertValid(":empty") }
        case("x-pseudo-element") { assertInvalid("::x-something-nobody-would-think-of, p") }
        case("webkit: qS and qSA shouldn't throw exception") { assertValid("span::-webkit-something-invalid") }
        case("webkit: User-action pseudo-classes are valid") {
            assertValid("span::-webkit-something-invalid:active")
            assertValid("span::-webkit-something-invalid:hover")
        }
        case("webkit: Nested pseudos are invalid") { assertInvalid("span::-webkit-something-invalid::before") }
        case("webkit-prefix without dash is invalid") { assertInvalid("span::-webkitfoo") }
        case("attribute selectors with missing right tokens succeed") {
            val page = wptPage("css/selectors/missing-right-token.html")
            val expected = page.elementsNamed("meta").single { it.hasAttribute("charset") }
            assertSame(expected, page.querySelector("meta[charset=\"utf-8\""))
            assertSame(expected, page.querySelector("meta[charset=\"utf-8"))
            assertEquals(1, page.byId("container").querySelectorAll("span:not([class]").size)
            assertEquals(1, page.byId("container").querySelectorAll("span:not([class").size)
        }
    }

    @Test
    fun `case of type selectors`() = runCases(3) {
        val page = wptPage("css/selectors/selectors-case-sensitive-001.html")
        val kelvin = TreeNode.createElement("\u212A")
        val kelvinWithNamespace = TreeNode.createElement("\u212A", "https://dummy.ns")
        page.byId("container").appendChild(kelvin)
        page.byId("container").appendChild(kelvinWithNamespace)
        case("CSS selector should match for Unicode uppercase element") {
            assertTrue(kelvin.matches("\\212A"))
        }
        case("Elements with namespace should work the same way") {
            assertTrue(kelvinWithNamespace.matches("\\212A"))
        }
        case("`querySelector` should not use Unicode case-folding") { assertNull(page.querySelector("k")) }
    }

    @Test
    fun `XML pages`() = runCases(3) {
        case("selectors-empty-001") {
            val page = wptXmlPage("css/selectors/selectors-empty-001.xml")
            val empty = page.querySelectorAll("tests[type=positive] > *")
            assertEquals(5, empty.size)
            assertEquals(empty, page.querySelectorAll("tests[type=positive] > :empty"))
            val notEmpty = page.querySelectorAll("tests[type=negative] > *")
            assertEquals(10, notEmpty.size)
            assertEquals(notEmpty, page.querySelectorAll("tests[type=negative] > :not(:empty)"))
        }
        case("selectors-namespace-001") {
            val page = wptXmlPage("css/selectors/selectors-namespace-001.xml")
            assertEquals(page.elementsNamed("test"), page.querySelectorAll("[test]"))
        }
        case("historical-xmlid") {
            assertNull(wptXmlPage("css/selectors/historical-xmlid.xht").querySelector("#a"))
        }
    }
}
