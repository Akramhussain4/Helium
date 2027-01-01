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
import kotlin.test.assertTrue

/**
 * Class and attribute selector tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef:
 * files of css/selectors/ and css/selectors/attribute-selectors/. The selectors come from their style sheets when the
 * test looks at computed styles.
 */
class WptCssClassTest {

    @Test
    fun `changed class`() = runCases(1) {
        case("class-selector-change") {
            val div = TreeNode.createElement("div")
            assertFalse(div.matches(".foo"))
            div.addClass("foo")
            assertTrue(div.matches(".foo"))
            div.removeClass("foo")
            assertFalse(div.matches(".foo"))
        }
    }

    @Test
    fun `escaped characters`() = runCases(2) {
        case("class-selector-escape-exclamation") {
            wptPage("css/selectors/class-selector-escape-exclamation.html").assertSelects(".visible\\!", "div")
        }
        case("attribute-selector-escape") {
            parsePage("<div id=\"div\" style=\"  \">hello</div>").assertSelects("[style=\\ \\ ]", "div")
        }
    }

    @Test
    fun `hash collision`() = runCases(1) {
        case("hash-collision") {
            val page = wptPage("css/selectors/hash-collision.html")
            for (name in listOf(
                "abetfx", "adqcne", "anztgy", "jkeyea", "ltjjvc", "osniry",
                "otgvil", "ppvdzg", "pwkbxn", "rkefup", "wsqwrf", "zzpnvg"
            )) {
                page.assertMatches(".$name", "d")
            }
        }
    }

    @Test
    fun `classes in other namespaces`() = runCases(5) {
        case("xml-class-selector") {
            val boxes = wptXmlPage("css/selectors/xml-class-selector.xml").elementsNamed("box")
            assertEquals(listOf(true, false), boxes.map { it.matches(".green") })
            assertEquals(listOf(false, true), boxes.map { it.matches("*[class~=\"green2\"]") })
        }
        val page = wptXmlPage("css/selectors/xml-class-selector-combinators.xml")
        case("Class selector matches an ancestor in an XML namespace") {
            page.assertMatches(".outer *|box", "descendant")
        }
        case("Class selector matches a parent in an XML namespace") {
            page.assertMatches(".parent > *|box", "child")
        }
        case("Class selector matches a previous sibling in an XML namespace") {
            page.assertMatches(".sibling + *|box", "next-sibling")
        }
        case("Changing class on an ancestor in an XML namespace updates style") {
            page.assertNotMatches(".dynamic *|box", "dynamic")
            page.byId("wrap").setAttribute("class", "dynamic")
            page.assertMatches(".dynamic *|box", "dynamic")
            page.byId("wrap").removeAttribute("class")
            page.assertNotMatches(".dynamic *|box", "dynamic")
        }
    }

    // The other 4 subtests change the attribute in ways that lead to the same values.
    @Test
    fun `style attribute`() = runCases(7) {
        val page = wptPage("css/selectors/attribute-selectors/style-attribute-selector.html")
        val container = page.byId("container")
        val changed = page.byId("t4")

        fun styles(empty: String, decorated: String, all: String) {
            container.assertSelects(".test[style]", all)
            container.assertSelects(".test[style=\"\"]", empty)
            container.assertSelects(".test[style*=\"text-decoration\"]", decorated)
            val sibling = if ("t4" in all) "sibling" else ""
            container.assertSelects(".test[style] + #sibling", sibling)
            val decoratedSibling = if ("t4" in decorated) "sibling" else ""
            container.assertSelects(".test[style*=\"text-decoration\"] + #sibling", decoratedSibling)
        }

        case("Match style attribute with no value") {
            page.assertMatches(".test[style]", "t1")
            page.assertMatches(".test[style=\"\"]", "t1")
            page.assertNotMatches(".test[style*=\"text-decoration\"]", "t1")
        }
        case("Match style attribute with empty value") {
            page.assertMatches(".test[style]", "t2")
            page.assertMatches(".test[style=\"\"]", "t2")
            page.assertNotMatches(".test[style*=\"text-decoration\"]", "t2")
        }
        case("Match style attribute with background value") {
            page.assertMatches(".test[style]", "t3")
            page.assertNotMatches(".test[style=\"\"]", "t3")
            page.assertMatches(".test[style*=\"text-decoration\"]", "t3")
        }
        case("Initially no style attribute to match") {
            styles(empty = "t1 t2", decorated = "t3", all = "t1 t2 t3")
        }
        case("Dynamically change style with Element.setAttribute") {
            changed.setAttribute("style", "text-decoration: underline")
            styles(empty = "t1 t2", decorated = "t3 t4", all = "t1 t2 t3 t4")
        }
        case("Dynamically remove style with Element.removeAttribute") {
            changed.removeAttribute("style")
            styles(empty = "t1 t2", decorated = "t3", all = "t1 t2 t3")
        }
        case("Dynamically remove style with Element.style") {
            changed.setAttribute("style", "")
            styles(empty = "t1 t2 t4", decorated = "t3", all = "t1 t2 t3 t4")
        }
    }

    @Test
    fun `value case outside of HTML`() = runCases(3) {
        val page = wptPage("css/selectors/attribute-selectors/attribute-case/value-case-sensitivity-svg.html")
        case("HTML element matches legacy attribute value case-insensitively.") {
            page.assertMatches("[type=\"foo\"]", "html-el")
        }
        case("SVG element matches legacy attribute value case-sensitively (no match).") {
            page.assertNotMatches("[type=\"foo\"]", "svg-el")
        }
        case("Empty-namespace element matches legacy attribute value case-sensitively.") {
            val element = TreeNode.createElement("unknown", namespace = null)
            element.setAttribute("type", "FOO")
            page.body.appendChild(element)
            assertFalse(element.matches("[type=\"foo\"]"))
        }
    }

    @Test
    fun `many attribute selectors`() = runCases(2) {
        case("selectors-attr-many") {
            val paragraphs = wptPage("css/selectors/selectors-attr-many.html").elementsNamed("p")
            assertEquals(listOf(false, true, true), paragraphs.map { it.matches("[color-me]") })
            assertEquals(listOf(false, false, true), paragraphs.map { it.matches("[color-me='blue']") })
        }
        case("selectors-attr-many-2") {
            val selector = "[x=\"y\"], ".repeat(56) + "[a=\"b\"][x]"
            wptPage("css/selectors/selectors-attr-many-2.html").assertMatches(selector, "target")
        }
    }

    @Test
    fun `white space in attribute selectors`() = runCases(1) {
        case("selectors-attr-white-space-001") {
            val page = wptPage("css/selectors/selectors-attr-white-space-001.html")
            val paragraphs = page.elementsNamed("p")
            val selectors = listOf("[ data-test-1]", "[data-test-2 ]", "[data-test-3 = x]", "[ |data-test-4]")
            selectors.forEachIndexed { i, selector ->
                assertEquals(listOf(paragraphs[i]), page.querySelectorAll(selector), selector)
            }
            assertInvalid("[ | data-test-4]", page)
        }
    }
}
