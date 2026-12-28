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

package com.theakram.helium.tree

import com.theakram.helium.HTMLParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class TreeNodeTrapsTest {

    private val nodesWithoutAttributes = listOf(
        TreeNode.createText("a"),
        TreeNode.createComment("a"),
        TreeNode.createProcessingInstruction("a", "id=\"b\""),
        TreeNode.createDocumentType("html"),
        TreeNode.createDocument(),
        TreeNode.createDocumentFragment(),
        TreeNode(type = NodeType.CDATA_SECTION, data = "a")
    )

    @Test
    fun `attributes of nodes that are not elements can not be changed`() {
        for (node in nodesWithoutAttributes) {
            assertFailsWith<IllegalStateException> { node.setAttribute("id", "a") }
            assertFailsWith<IllegalStateException> { node.setAttributeNS(null, "id", "a") }
            assertFailsWith<IllegalStateException> { node.setAttributeNS(null, null, "id", "a") }
            assertFailsWith<IllegalStateException> { node.removeAttribute("id") }
            assertFailsWith<IllegalStateException> { node.removeAttributeNS(null, "id") }
            assertEquals(emptyList(), node.attributes)
        }
    }

    @Test
    fun `nodes that are not elements have no attributes to read`() {
        for (node in nodesWithoutAttributes) {
            assertNull(node.getAttribute("id"))
            assertNull(node.getAttributeNS(null, "id"))
            assertFalse(node.hasAttribute("id"))
            assertFalse(node.hasAttributeNS(null, "id"))
        }
    }

    @Test
    fun `setting an ID on a text node does not break form owners`() {
        val body = HTMLParser().parse("<input>x<div></div>").body()
        val (input, text, div) = body.children
        div.setAttribute("id", "i")
        input.setAttribute("form", "i")
        assertFailsWith<IllegalStateException> { text.setAttribute("id", "i") }
        body.removeChild(text)
        val form = TreeNode.createElement("form", attributes = listOf(Attribute(localName = "id", value = "i")))
        body.insertBefore(form, input)
        assertEquals(form, input.formOwner)
    }

    @Test
    fun `setting data on an element does not change its markup`() {
        val p = TreeNode.createElement("p").also { it.appendChild(TreeNode.createText("a")) }
        p.data = "b"
        assertEquals("<p>a</p>", p.outerHtml())
        assertEquals("a", p.textContent)
    }

    @Test
    fun `toString gives the node alone on one line`() {
        val body = HTMLParser().parse("<!DOCTYPE html><p class=b id=a>x\ny<b>z</b></p><svg><a></a></svg>").body()
        val (p, svg) = body.children
        assertEquals("<p id=\"a\">", p.toString())
        assertEquals("\"x\\ny\"", p.firstChild.toString())
        assertEquals("<b>", p.lastChild.toString())
        assertEquals("<svg a>", svg.firstChild.toString())
        assertEquals("<!DOCTYPE html>", body.root.firstChild.toString())
        assertEquals("#document", body.root.toString())
        assertEquals("#document-fragment", TreeNode.createDocumentFragment().toString())
        assertEquals("<!-- a -->", TreeNode.createComment("a").toString())
        assertEquals("<?a b?>", TreeNode.createProcessingInstruction("a", "b").toString())
        assertEquals("<![CDATA[a]]>", TreeNode(type = NodeType.CDATA_SECTION, data = "a").toString())
    }

    @Test
    fun `toString does not stop the parser from appending to the data`() {
        val text = TreeNode.createText("a\r")
        text.appendData('b'.code)
        assertEquals("\"a\\rb\"", text.toString())
        assertTrue(text.isAppendingData)
        assertEquals("a\rb", text.data)
    }

    @Test
    fun `toString cuts off what is long`() {
        // A quotation mark and the text, 80 characters in all, fit without the quotation mark that ends it
        assertEquals("\"" + "a".repeat(78) + "\"", TreeNode.createText("a".repeat(78)).toString())
        assertEquals("\"" + "a".repeat(79) + "…", TreeNode.createText("a".repeat(79)).toString())
        assertEquals("\"" + "a".repeat(79) + "…", TreeNode.createText("a".repeat(100_000)).toString())
        // Not between the two halves of a surrogate pair
        assertEquals("\"" + "a".repeat(78) + "…", TreeNode.createText("a".repeat(78) + "😀b").toString())

        val element = TreeNode.createElement("p").also { it.setAttribute("id", "a".repeat(100)) }
        assertEquals("<p id=\"" + "a".repeat(73) + "…", element.toString())
    }

    private fun TreeNode.body(): TreeNode = findChildElement("html")!!.findChildElement("body")!!
}
