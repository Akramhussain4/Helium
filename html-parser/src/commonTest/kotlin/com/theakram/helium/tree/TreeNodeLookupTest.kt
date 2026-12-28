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
import kotlin.test.assertNull
import kotlin.test.assertSame

internal class TreeNodeLookupTest {

    private fun fragment(html: String): TreeNode = HTMLParser().parseFragment(html, TreeNode.createElement("div"))

    private fun labels(nodes: Sequence<TreeNode>): String =
        nodes.joinToString(" ") { it.localName ?: it.data.orEmpty() }

    @Test
    fun `descendants are in tree order without the node itself`() {
        val div = fragment("<div><p>1<b>2</b>3</p><!--4--><i><u></u></i></div>5").firstChild!!
        assertEquals("p 1 b 2 3 4 i u", labels(div.descendants()))
        assertEquals("", labels(TreeNode.createText("x").descendants()))
        assertEquals("", labels(TreeNode.createElement("p").descendants()))
    }

    @Test
    fun `descendants can be gone through more than once and see later changes`() {
        val div = fragment("<p>1</p>")
        val descendants = div.descendants()
        assertEquals("p 1", labels(descendants))
        div.appendChild(TreeNode.createElement("hr"))
        assertEquals("p 1 hr", labels(descendants))
    }

    @Test
    fun `a copy of the descendants can be used to change the tree`() {
        val div = fragment("<p>1<!--a--></p><!--b-->2")
        div.descendants().toList().filter { it.type == NodeType.COMMENT }.forEach { it.parent!!.removeChild(it) }
        assertEquals("<p>1</p>2", div.innerHtml())
    }

    @Test
    fun `template contents are not descendants`() {
        val fragment = fragment("<template><p id=a>x</p></template><b>y</b>")
        assertEquals("template b y", labels(fragment.descendants()))
        assertEquals("y", fragment.textContent)
        assertNull(fragment.getElementById("a"))

        val template = fragment.firstChild!!
        assertEquals("", template.textContent)
        assertEquals("p x", labels(template.templateContent!!.descendants()))
        assertEquals("x", template.templateContent!!.textContent)
        assertEquals("p", template.templateContent!!.getElementById("a")?.localName)
    }

    @Test
    fun `textContent joins the text of an element and leaves out comments`() {
        val fragment = fragment("a<p>b<b>c</b><!--d--><?e f?></p><script>g</script><style>h</style>")
        fragment.firstChild!!.let { assertEquals("a", it.textContent) }
        assertEquals("abcgh", fragment.textContent)
        assertEquals("bc", fragment.children[1].textContent)
        assertEquals("", TreeNode.createElement("p").textContent)

        val cdata = TreeNode(type = NodeType.CDATA_SECTION, data = "i")
        fragment.appendChild(cdata)
        assertEquals("abcghi", fragment.textContent)
        assertEquals("i", cdata.textContent)
    }

    @Test
    fun `textContent of other nodes is their data or null`() {
        assertEquals("a", TreeNode.createText("a").textContent)
        assertEquals("a", TreeNode.createComment("a").textContent)
        assertEquals("a=b", TreeNode.createProcessingInstruction("x", "a=b").textContent)
        assertNull(TreeNode.createDocumentType("html").textContent)
        assertNull(HTMLParser().parse("<p>a").textContent)
        assertEquals("", TreeNode.createText("a").also { it.data = null }.textContent)
    }

    @Test
    fun `getElementById finds the first element in tree order`() {
        val document = HTMLParser().parse("<div><p><b id=x></b></p></div><i id=x></i><u id=X></u>")
        assertEquals("b", document.getElementById("x")?.localName)
        assertEquals("u", document.getElementById("X")?.localName)
        assertNull(document.getElementById("y"))
    }

    @Test
    fun `getElementById looks only below the node`() {
        val div = fragment("<div id=x><p id=y></p></div>").firstChild!!
        assertNull(div.getElementById("x"))
        assertSame(div.firstChild, div.getElementById("y"))
    }

    @Test
    fun `getElementById ignores empty IDs and attributes in a namespace`() {
        val div = fragment("<p id></p>")
        assertNull(div.getElementById(""))
        div.firstChild!!.setAttributeNS("urn:x", "id", "a")
        assertNull(div.getElementById("a"))
        div.firstChild!!.setAttribute("id", "a")
        assertSame(div.firstChild, div.getElementById("a"))
    }

    @Test
    fun `deep trees do not overflow the stack`() {
        val depth = 100_000
        val html = HTMLParser().parse("<div>".repeat(depth) + "<p id=x>y").findChildElement("html")!!
        // The head, the body, the divs, the p and the text
        assertEquals(depth + 4, html.descendants().count())
        assertEquals("p", html.getElementById("x")?.localName)
        assertEquals("y", html.textContent)
    }
}
