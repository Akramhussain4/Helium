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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * The files of web-platform-tests dom/nodes/ named above the tests
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomScopeTest {

    // ParentNode-querySelector-All-scope.html, whose two subtests with XML documents are in WptDomXmlTest

    private val allScopePage = parsePage(
        """
        <!DOCTYPE html>
        <div>
          <p><span>hello</span></p>
          <p id="p2">hey</p>
          <div id="d2">div</div>
        </div>

        <div id="structure1">
          <div>
            <span id="descendant-span"></span>
          </div>
        </div>

        <ul id="structure2">
          <li id="alpha">Alpha</li>
          <li id="beta">
            Beta
            <ul>
              <li id="gamma">Gamma</li>
              <li id="delta">Delta</li>
            </ul>
          </li>
        </ul>
        """.trimIndent()
    )
    private val allScopeDiv = assertNotNull(allScopePage.querySelector("div"))
    private val allScopeP = assertNotNull(allScopePage.querySelector("p"))

    @Test
    fun `querySelector with scope and children`() {
        assertSame(allScopeP, allScopeDiv.querySelector(":scope > p"))
        assertNull(allScopeDiv.querySelector(":scope > span"))
    }

    @Test
    fun `querySelectorAll with scope and children`() {
        assertEquals(listOf(allScopeP, allScopePage.byId("p2")), allScopeDiv.querySelectorAll(":scope > p"))
        assertEquals(emptyList(), allScopeDiv.querySelectorAll(":scope > span"))
    }

    @Test
    fun `querySelector with scope in a selector list`() {
        assertSame(allScopeP, allScopeDiv.querySelector(":scope > p, :scope > div"))
    }

    @Test
    fun `querySelectorAll with scope in a selector list`() {
        assertEquals(
            listOf(allScopeP, allScopePage.byId("p2"), allScopePage.byId("d2")),
            allScopeDiv.querySelectorAll(":scope > p, :scope > div")
        )
    }

    @Test
    fun `querySelector with children of scope does not match descendants`() {
        assertNull(allScopePage.byId("structure1").querySelector(":scope > span"))
    }

    @Test
    fun `querySelectorAll with children of scope only matches direct children`() {
        assertEquals(
            listOf("alpha", "beta"),
            allScopePage.byId("structure2").querySelectorAll(":scope > li").ids()
        )
    }

    // ParentNode-querySelector-scope.html

    private val scopePage =
        parsePage("<!DOCTYPE html>\n<div><h1 id=\"test\"></h1><p><span>hello</span></p></div>")
    private val scopeDiv = assertNotNull(scopePage.querySelector("div"))
    private val scopeP = assertNotNull(scopePage.querySelector("p"))

    @Test
    fun `querySelector with scope`() {
        assertSame(scopeP, scopeDiv.querySelector(":scope > p"))
        assertNull(scopeDiv.querySelector(":scope > span"))
    }

    @Test
    fun `querySelector with ID and sibling`() {
        assertSame(scopeP, scopeDiv.querySelector("#test + p"))
        assertNull(scopeP.querySelector("#test + p"))
    }

    @Test
    fun `querySelectorAll with scope`() {
        assertEquals(listOf(scopeP), scopeDiv.querySelectorAll(":scope > p"))
        assertEquals(emptyList(), scopeDiv.querySelectorAll(":scope > span"))
    }

    @Test
    fun `querySelectorAll with ID and sibling`() {
        assertEquals(listOf(scopeP), scopeDiv.querySelectorAll("#test + p"))
        assertEquals(emptyList(), scopeP.querySelectorAll("#test + p"))
    }

    // ParentNode-querySelector-scope-in-not.html

    @Test
    fun `scope nested in not`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div id="fixture">
              <div data-main>
                <div data-item>
                  <div data-side>
                    <div data-main>
                      <div data-item>
                        <div data-side></div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            """.trimIndent()
        )
        for (element in page.querySelectorAll("[data-main]")) {
            val selector = ":scope [data-side]:not(:scope [data-item] [data-item] [data-side])"
            assertEquals(1, element.querySelectorAll(selector).size)
        }
    }

    // ParentNode-querySelectorAll-scope-colon-id-class.html

    private val colonPage = parsePage(
        """
        <!DOCTYPE html>
        <div class="sm:block" id="parentDiv">
          <span id="targetSpan"></span>
        </div>
        <div id=":r3:"></div>
        """.trimIndent()
    )

    @Test
    fun `child of scope with a colon in its class`() {
        assertEquals(
            listOf(colonPage.byId("targetSpan")),
            colonPage.byId("parentDiv").querySelectorAll(":scope > span")
        )
    }

    @Test
    fun `scope with a colon in its ID`() {
        assertNull(colonPage.byId(":r3:").querySelector(":scope"))
    }

    // ParentNode-querySelector-orphan-scope.html

    private fun orphan(): TreeNode {
        val parent = TreeNode.createElement("div")
        parent.setAttribute("id", "fuz")
        val child = TreeNode.createElement("span")
        child.setAttribute("id", "buz")
        parent.appendChild(child)
        return parent
    }

    @Test
    fun `querySelectorAll on an orphan does not return the element itself`() {
        assertEquals(0, orphan().querySelectorAll("#fuz").size)
    }

    @Test
    fun `descendant selector on an orphan`() {
        val parent = orphan()
        val results = parent.querySelectorAll("#fuz #buz")
        assertEquals(1, results.size)
        assertSame(parent.firstChild, results[0])
    }

    // ParentNode-querySelector-parent-context.html

    @Test
    fun `selector with an ancestor of the context element`() {
        val page = parsePage("<!DOCTYPE html>\n<div id=\"container\"></div>")
        val container = page.byId("container")
        container.setInnerHtml("<div><section><span></span></section></div>")
        val section = assertNotNull(container.querySelector("section"))
        val span = assertNotNull(container.querySelector("span"))
        assertSame(span, section.querySelector("div section span"))
    }

    // ParentNode-querySelector-nested.html

    @Test
    fun `query in the result of another`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div>
              <span id="span1">Actions</span>
              <ul>
                <li>
                  <a href="/">
                    <span id="span2">Link</span>
                  </a>
                </li>
              </ul>
            </div>
            """.trimIndent()
        )
        val anchor = assertNotNull(page.querySelector("a"))
        assertSame(page.byId("span2"), anchor.querySelector("span"))
    }

    // Element-querySelectorAll-context-element.html

    private val contextElementPage = parsePage(
        """
        <!DOCTYPE html>
        <div id="test-container">
          <div class="root" id="root">
            <table>
              <tbody>
                <tr id="row"></tr>
              </tbody>
            </table>
          </div>
        </div>
        """.trimIndent()
    )
    private val row = listOf(contextElementPage.byId("row"))

    @Test
    fun `query from document`() {
        assertEquals(row, contextElementPage.querySelectorAll(".root table tbody tr"))
    }

    @Test
    fun `query without root class`() {
        assertEquals(row, contextElementPage.byId("root").querySelectorAll("table tbody tr"))
    }

    @Test
    fun `query with root class`() {
        assertEquals(row, contextElementPage.byId("root").querySelectorAll(".root table tbody tr"))
    }

    // ParentNode-querySelectors-exclusive.html

    @Test
    fun `queries do not include the context element`() {
        val button = TreeNode.createElement("button")
        fun checkNoMatches() {
            for (selector in listOf("*", "button", "button, span")) {
                assertNull(button.querySelector(selector), selector)
                assertEquals(emptyList(), button.querySelectorAll(selector), selector)
            }
        }
        checkNoMatches()
        button.setInnerHtml("text")
        checkNoMatches()
    }

    // ParentNode-querySelector-external-siblings.html

    private val siblingsPage = parsePage("<!DOCTYPE html>\n<body></body>")
    private val body = assertNotNull(siblingsPage.querySelector("body"))

    private fun appendToBody(tagName: String, html: String): TreeNode {
        val element = TreeNode.createElement(tagName)
        element.setInnerHtml(html)
        body.appendChild(element)
        return element
    }

    private fun makeList(): TreeNode = appendToBody(
        "ul",
        """
        <li class="before">
          <div class="userContainer"><strong>
            <a class="avatar" href="/outside"></a>
          </strong></div>
        </li>
        <li class="scope">
          <div class="userContainer"><strong>
            <a class="avatar" href="/inside"></a>
          </strong></div>
        </li>
        """.trim()
    )

    private fun assertOnlyMatch(expected: TreeNode?, root: TreeNode, selector: String) {
        assertSame(expected, root.querySelector(selector))
        assertEquals(listOfNotNull(expected), root.querySelectorAll(selector))
    }

    @Test
    fun `child-only queries do not match in a preceding sibling`() {
        val root = makeList().childElements.last()
        val match = assertNotNull(root.querySelector("a"))
        assertOnlyMatch(match, root, ".userContainer > strong > a.avatar[href]")
    }

    @Test
    fun `queries match external ancestors and multiple siblings`() {
        val list = makeList()
        val root = list.childElements.last()
        val match = assertNotNull(root.querySelector("a"))
        list.setAttribute("class", "ancestor")
        val before = list.childElements.first()
        val earlierSibling = TreeNode.createElement("li")
        earlierSibling.setAttribute("class", "earlier-sibling")
        list.insertBefore(earlierSibling, before)

        val selector = ".ancestor > .earlier-sibling + .before + .scope > " +
            ".userContainer > strong > a.avatar[href]"
        assertOnlyMatch(match, root, selector)

        list.removeChild(before)
        assertOnlyMatch(null, root, selector)
    }

    @Test
    fun `queries find an internal sibling chain when the root does not match the parent selector`() {
        val container = appendToBody(
            "div",
            """
            <div class="before"></div>
            <div class="match-parent"></div>
            <section>
              <span class="target"></span>
              <div class="before"></div>
              <div class="match-parent"><span class="target"></span></div>
            </section>
            """.trim()
        )
        val root = container.childElements.last()
        val nestedMatch = root.childElements.last().childElements.first()
        assertOnlyMatch(nestedMatch, root, ".before + .match-parent > .target")
    }

    @Test
    fun `subject sibling chains only match within the query root`() {
        val chain = """
            <div class="chain-start"></div>
            <div class="chain-middle"></div>
            <div class="chain-end"></div>"""
        val container = appendToBody(
            "div",
            """$chain
            <section class="query-root target">
              <div class="target"></div>
            </section>"""
        )
        val root = container.childElements.last()
        val selector = ".chain-start + .chain-middle + .chain-end + .target"
        assertOnlyMatch(null, root, selector)

        root.setInnerHtml("""$chain<div class="target"></div>""")
        assertOnlyMatch(root.childElements.last(), root, selector)
    }
}
