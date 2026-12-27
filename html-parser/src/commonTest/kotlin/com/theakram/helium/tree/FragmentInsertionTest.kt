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
import kotlin.test.assertSame

/**
 * Inserting a document fragment inserts its children.
 *
 * Spec: https://dom.spec.whatwg.org/#concept-node-insert
 */
internal class FragmentInsertionTest {

    private fun fragment(html: String): TreeNode = HTMLParser().parseFragment(html, TreeNode.createElement("div"))

    @Test
    fun `appending a parsed fragment moves its children`() {
        val div = TreeNode.createElement("div")
        val fragment = fragment("a<b>1</b><i>2</i>")
        val bold = fragment.children[1]
        div.appendChild(fragment)

        assertEquals("<div>a<b>1</b><i>2</i></div>", div.outerHtml())
        assertSame(div, bold.parent)
        assertEquals(emptyList(), fragment.children)
        assertEquals(null, fragment.parent)
    }

    @Test
    fun `a fragment's children go before the reference child in order`() {
        val div = TreeNode.createElement("div")
        val last = TreeNode.createElement("hr")
        div.appendChild(last)
        div.insertBefore(fragment("<b></b><i></i>"), last)
        div.insertBefore(TreeNode.createDocumentFragment(), last)
        assertEquals("<b></b><i></i><hr>", div.innerHtml())
    }

    @Test
    fun `template contents can not be inserted into themselves`() {
        val template = TreeNode.createElement("template")
        val contents = template.templateContent!!
        val child = TreeNode.createElement("p")
        contents.appendChild(child)
        assertFailsWith<IllegalArgumentException> { child.appendChild(contents) }
        assertFailsWith<IllegalArgumentException> { contents.appendChild(contents) }
        assertEquals("<p></p>", template.innerHtml())
    }

    @Test
    fun `inserted form controls get the form they are inserted into`() {
        val form = TreeNode.createElement("form")
        val fragment = fragment("<p><input></p>")
        val input = fragment.children[0].children[0]
        form.appendChild(fragment)
        assertSame(form, input.formOwner)
    }

    @Test
    fun `inserted options update the selectedcontent element`() {
        val document = HTMLParser().parse("<select><button><selectedcontent></selectedcontent></button></select>")
        val select = document.findChildElement("html")!!.findChildElement("body")!!.findChildElement("select")!!
        select.appendChild(HTMLParser().parseFragment("<option>one<option selected>two", TreeNode.createElement("select")))
        val selectedcontent = select.findChildElement("button")!!.findChildElement("selectedcontent")!!
        assertEquals("two", selectedcontent.innerHtml())
    }

    @Test
    fun `large fragments are inserted in linear time`() {
        val div = TreeNode.createElement("div")
        div.appendChild(fragment("<br>".repeat(200_000)))
        assertEquals(200_000, div.children.size)
        div.insertBefore(fragment("<hr>".repeat(200_000)), div.lastChild)
        assertEquals(400_000, div.children.size)
        assertEquals("hr", div.children[399_998].localName)
        assertEquals("br", div.children[399_999].localName)
    }

    @Test
    fun `a selectedcontent update waits until every child of a fragment is inserted`() {
        val document = HTMLParser().parse("<select><button><selectedcontent></selectedcontent></button></select>")
        val button = document.findChildElement("html")!!.findChildElement("body")!!
            .findChildElement("select")!!.findChildElement("button")!!
        val selectedcontent = button.findChildElement("selectedcontent")!!
        val rule = TreeNode.createElement("hr")
        selectedcontent.appendChild(rule)
        val fragment = TreeNode.createDocumentFragment()
        fragment.appendChild(TreeNode.createElement("option", attributes = listOf(Attribute(localName = "selected", value = ""))))
        fragment.appendChild(TreeNode.createElement("b"))
        fragment.children[0].appendChild(TreeNode.createText("x"))

        selectedcontent.insertBefore(fragment, rule)

        // Copying the option replaces the selectedcontent element's children, so it removes the option itself from the
        // select element, which leaves nothing selected to copy
        assertEquals("", selectedcontent.innerHtml())
        assertEquals(emptyList(), fragment.children)
    }

    @Test
    fun `insertions the DOM does not allow throw and change nothing`() {
        val div = TreeNode.createElement("div")
        val parsed = HTMLParser().parse("<!doctype html><p>x")
        assertFailsWith<IllegalArgumentException> { div.appendChild(parsed) }
        assertFailsWith<IllegalArgumentException> { TreeNode.createText("x").appendChild(div) }
        assertFailsWith<IllegalArgumentException> { div.appendChild(TreeNode.createDocumentType("html")) }
        assertFailsWith<IllegalArgumentException> { parsed.appendChild(TreeNode.createText("x")) }
        assertFailsWith<IllegalArgumentException> { parsed.appendChild(div) }
        assertEquals(emptyList(), div.children)

        val document = TreeNode.createDocument()
        val two = fragment("<b></b><i></i>")
        assertFailsWith<IllegalArgumentException> { document.appendChild(two) }
        assertFailsWith<IllegalArgumentException> { document.appendChild(fragment("a<b></b>")) }
        assertEquals(2, two.children.size)
        val html = TreeNode.createElement("html")
        document.appendChild(html)
        assertFailsWith<IllegalArgumentException> { document.appendChild(TreeNode.createDocumentType("html")) }
        document.insertBefore(TreeNode.createDocumentType("html"), html)
        document.appendChild(TreeNode.createComment("end"))
        assertEquals("<!DOCTYPE html><html></html><!--end-->", document.innerHtml())
    }
}
