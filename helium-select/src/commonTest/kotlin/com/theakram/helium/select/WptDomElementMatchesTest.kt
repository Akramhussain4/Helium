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
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * web-platform-tests dom/nodes/Element-matches.html, with the functions of Element-matches.js and
 * Element-matches-init.js, at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomElementMatchesTest {
    private val page = WptDomSelectorsPage()

    @Test
    fun `special selectors`() = runCases(expectedCount = 6) {
        val elements = listOf(
            "DIV Element" to page.element,
            "NULL Element" to TreeNode.createElement("null"),
            "UNDEFINED Element" to TreeNode.createElement("undefined")
        )
        for ((type, element) in elements) {
            // JavaScript turns null and undefined into these strings
            for (selector in listOf("null", "undefined")) {
                case("$type.matches($selector)") {
                    assertEquals(element.localName == selector, element.matches(selector))
                }
            }
        }
    }

    @Test
    fun `invalid selectors`() = runCases(expectedCount = 68) {
        for ((type, element) in listOf("Detached Element" to page.detached, "In-document Element" to page.element)) {
            for (test in invalidSelectors) {
                case("$type.matches: ${test.name}: ${test.selector}") {
                    assertFailsWith<SelectorSyntaxException> { element.matches(test.selector) }
                }
            }
        }
    }

    @Test
    fun `valid selectors in a document`() =
        runMatches("In-document", page.document, validSelectors.forContext("document", TEST_MATCH), 151)

    @Test
    fun `valid selectors in a detached element`() =
        runMatches("Detached", page.detached, validSelectors.forContext("detached", TEST_MATCH), 145)

    @Test
    fun `valid selectors in a fragment`() =
        runMatches("Fragment", page.fragment, validSelectors.forContext("fragment", TEST_MATCH), 145)

    // WPT also passes the element that ctx selects to matches(), which ignores it
    @Test
    fun `scoped selectors in a document`() =
        runMatches("In-document", page.document, scopedSelectors.forContext("document", TEST_MATCH), 145)

    private fun runMatches(type: String, root: TreeNode, tests: List<WptSelector>, expectedCount: Int) =
        runCases(expectedCount) {
            for (test in tests) {
                val refNode = if (test.ctx == null) "no refNodes" else "refNode Element"
                case("$type Element.matches: ${test.name} (with $refNode): ${test.selector}") {
                    for (id in test.expect) {
                        val element = assertNotNull(root.querySelector("#$id"))
                        assertTrue(element.matches(test.selector), "The element #$id should match the selector.")
                    }
                    for (id in test.unexpected) {
                        val element = assertNotNull(root.querySelector("#$id"))
                        assertFalse(element.matches(test.selector), "The element #$id should not match the selector.")
                    }
                }
            }
        }
}
