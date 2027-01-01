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

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * web-platform-tests dom/nodes/ParentNode-querySelector-All.html, with the functions of
 * ParentNode-querySelector-All.js, at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomQuerySelectorAllTest {
    private val page = WptDomSelectorsPage()

    private val contexts = listOf(
        "Document" to page.document,
        "Detached Element" to page.detached,
        "Fragment" to page.fragment,
        "In-document Element" to page.element
    )

    @Test
    fun `special selectors`() = runCases(expectedCount = 20) {
        for ((type, root) in contexts) {
            // JavaScript turns null and undefined into these strings
            for (tagName in listOf("null", "undefined")) {
                case("$type.querySelectorAll $tagName") {
                    assertEquals(1, root.querySelectorAll(tagName).size)
                }
                case("$type.querySelector $tagName") {
                    assertEquals(tagName, assertNotNull(root.querySelector(tagName)).localName)
                }
            }
            case("$type.querySelectorAll tree order") {
                assertEquals(root.elements(), root.querySelectorAll("*"))
            }
        }
    }

    @Test
    fun `the list of matches is static`() = runCases(expectedCount = 8) {
        for ((type, root) in contexts) {
            val before = root.querySelectorAll("div")
            val sizeBefore = before.size
            case("$type: static NodeList") {
                val parent = if (root.type == NodeType.DOCUMENT) page.document.byId("body") else root
                parent.appendChild(TreeNode.createElement("div"))
                assertEquals(sizeBefore, before.size)
            }
            case("$type: new NodeList") {
                assertEquals(sizeBefore + 1, root.querySelectorAll("div").size)
            }
        }
    }

    @Test
    fun `invalid selectors`() = runCases(expectedCount = 340) {
        for ((type, root) in contexts + ("Empty Element" to TreeNode.createElement("div"))) {
            for (test in invalidSelectors) {
                case("$type.querySelector: ${test.name}: ${test.selector}") {
                    assertFailsWith<SelectorSyntaxException> { root.querySelector(test.selector) }
                }
                case("$type.querySelectorAll: ${test.name}: ${test.selector}") {
                    assertFailsWith<SelectorSyntaxException> { root.querySelectorAll(test.selector) }
                }
            }
        }
    }

    @Test
    fun `valid selectors in a document`() = runValidSelectors("Document", page.document, "document", 394)

    @Test
    fun `valid selectors in a detached element`() =
        runValidSelectors("Detached Element", page.detached, "detached", 396)

    @Test
    fun `valid selectors in a fragment`() = runValidSelectors("Fragment", page.fragment, "fragment", 396)

    @Test
    fun `valid selectors in an element of a document`() {
        page.document.byId("body").appendChild(page.outOfScope)
        runValidSelectors("In-document Element", page.element, "element", 396)
    }

    private fun runValidSelectors(type: String, root: TreeNode, context: String, expectedCount: Int) =
        runCases(expectedCount) {
            for (test in validSelectors.forContext(context, TEST_QSA)) {
                case("$type.querySelectorAll: ${test.name}: ${test.selector}") {
                    val all = root.querySelectorAll(test.selector)
                    assertEquals(test.expect, all.map { it.getAttribute("id") })
                    assertFalse(all.any { it.hasAttribute("data-clone") }, "Matched a cloned element")
                }
                case("$type.querySelector: ${test.name}: ${test.selector}") {
                    val found = root.querySelector(test.selector)
                    if (test.expect.isEmpty()) {
                        assertNull(found)
                    } else {
                        assertEquals(test.expect.first(), assertNotNull(found).getAttribute("id"))
                        assertSame(root.querySelectorAll(test.selector).first(), found)
                        assertFalse(found.hasAttribute("data-clone"), "Matched a cloned element")
                    }
                }
            }
        }
}
