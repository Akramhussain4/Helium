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

import com.theakram.helium.tree.Namespaces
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
internal class WptDomChangeTest {

    // ParentNode-querySelector-attribute-change.html

    @Test
    fun `changing attributes`() = runCases(expectedCount = 7) {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div id="id">
              <span id="id-span-1"></span>
              <span></span>
            </div>

            <div id="class">
              <span id="class-span-1" class="foo"></span>
              <span id="class-span-2"></span>
            </div>

            <div id="hidden">
              <span id="hidden-span-1" hidden></span>
              <span id="hidden-span-2"></span>
            </div>

            <div id="style">
              <span id="style-span-1" style="display:inline-block;"></span>
              <span id="style-span-2"></span>
            </div>

            <div id="readonly">
              <input id="readonly-input-1" readonly>
              <input id="readonly-input-2">
            </div>

            <div id="width">
              <img id="width-img-1" width="200">
              <img id="width-img-2">
            </div>

            <div id="height">
              <img id="height-img-1" height="200">
              <img id="height-img-2">
            </div>
            """.trimIndent()
        )
        for (attribute in listOf("id", "class", "hidden", "style", "readonly", "width", "height")) {
            case("$attribute attribute") {
                val div = page.byId(attribute)
                val (node1, node2) = div.childElements
                assertSame(node1, div.querySelector("[$attribute]"))
                assertSame(node2, div.querySelector(":not([$attribute])"))
                node1.removeAttribute(attribute)
                assertNull(div.querySelector("[$attribute]"))
                assertSame(node1, div.querySelector(":not([$attribute])"))
            }
        }
    }

    // ParentNode-querySelector-class-change.html

    @Test
    fun `changing classes`() = runCases(expectedCount = 6) {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <svg id="svg">
              <g id="g" class="a" />
            </svg>
            <div id="div">
              <span id="span" class="one"></span>
            </div>
            """.trimIndent()
        )
        val g = page.byId("g")
        val svgSelectors = listOf("simple" to ".a", "compound" to "g.a", "complex" to "svg g.a")
        for ((name, selector) in svgSelectors) {
            case("svg $name class") {
                g.setAttributeNS(null, "class", "a")
                assertSame(g, page.querySelector(selector))
                g.setAttributeNS(null, "class", "b")
                assertNull(page.querySelector(selector))
            }
        }
        val span = page.byId("span")
        val htmlSelectors = listOf(
            Triple("simple", ".one", "b"),
            Triple("compound", "span.one", "two"),
            Triple("complex", "div span.one", "two")
        )
        for ((name, selector, newClass) in htmlSelectors) {
            case("html $name class") {
                span.setAttribute("class", "one")
                assertSame(span, page.querySelector(selector))
                span.setAttribute("class", newClass)
                assertNull(page.querySelector(selector))
            }
        }
    }

    // ParentNode-querySelector-dupe-id.html

    private val dupeIdPage = "<html><div id=\"test1\"><div id=\"test2\"></div></div></html>"

    @Test
    fun `ID in a cloned element`() {
        val root = parsePage(dupeIdPage).childElements.single()
        val test1Clone = assertNotNull(root.querySelector("#test1")).deepCopy()
        val test2 = assertNotNull(test1Clone.querySelector("#test2"))
        assertSame(test2, test1Clone.querySelector("[id=test2]"))
        assertSame(test2, test1Clone.querySelectorAll("#test2")[0])
    }

    @Test
    fun `duplicated ID in a connected cloned element`() {
        val root = parsePage(dupeIdPage).childElements.single()
        val test1Clone = assertNotNull(root.querySelector("#test1")).deepCopy()
        root.appendChild(test1Clone)
        val test2 = assertNotNull(test1Clone.querySelector("#test2"))
        assertSame(test2, test1Clone.querySelector("[id=test2]"))
    }

    // ParentNode-querySelector-innerHTML.html

    @Test
    fun `nodes inserted by innerHTML`() {
        val div = TreeNode.createElement("div")
        assertEquals("", div.innerHtml())
        div.setInnerHtml("<div id=\"inner-div\"><span id=\"inner-span\"></span></div>")
        val innerDiv = div.childElements.first()
        assertSame(innerDiv, div.querySelector("div"))
        assertSame(innerDiv.childElements.first(), div.querySelector("span"))
    }

    // ParentNode-querySelectorAll-removed-elements.html

    @Test
    fun `removed elements are not returned`() {
        val page = parsePage("<!DOCTYPE html>\n<div id=\"container\"></div>")
        val container = assertNotNull(page.querySelector("#container"))
        fun ids() = container.querySelectorAll("a.test").ids()

        container.setInnerHtml("<a id=\"link-a\" class=\"test\">a link</a>")
        assertEquals(listOf("link-a"), ids())
        container.setInnerHtml("<a id=\"link-b\" class=\"test\"><img src=\"foo.jpg\"></a>")
        assertEquals(listOf("link-b"), ids())
        container.setInnerHtml("<a id=\"link-a\" class=\"test\">a link</a>")
        assertEquals(listOf("link-a"), ids())
    }

    // ParentNode-querySelectorAll-svg-append.html

    private val svgPage = parsePage("<!DOCTYPE html>\n<svg></svg>\n<div>\n  <p>foo</p>\n</div>")

    @Test
    fun `descendant of div`() {
        val div = assertNotNull(svgPage.querySelector("div"))
        assertEquals(1, div.querySelectorAll("div p").size)
    }

    @Test
    fun `nodes appended to svg`() {
        val svg = assertNotNull(svgPage.querySelector("svg"))
        val g = TreeNode.createElement("g", Namespaces.SVG)
        svg.appendChild(g)
        g.appendChild(TreeNode.createElement("circle", Namespaces.SVG))
        assertEquals(1, g.querySelectorAll("g circle").size)
        assertEquals(1, g.querySelectorAll("g>circle").size)
        assertEquals(1, g.querySelectorAll("circle").size)
    }

    // DocumentFragment-querySelectorAll-after-modification.html

    @Test
    fun `fragment after modification`() {
        val fragment = TreeNode.createDocumentFragment()
        fragment.appendChild(TreeNode.createElement("div"))
        assertEquals(emptyList(), fragment.querySelectorAll("img"))
        fragment.appendChild(TreeNode.createElement("div"))
        assertEquals(emptyList(), fragment.querySelectorAll("img"))
    }
}
