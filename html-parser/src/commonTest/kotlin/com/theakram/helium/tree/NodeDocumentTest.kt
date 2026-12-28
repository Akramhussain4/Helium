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
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Finding a node's document goes up through the hosts of the template contents the node is in. Removing a node needs
 * its document, so it must not recurse once for each of [DEPTH] nested templates.
 *
 * Spec: https://dom.spec.whatwg.org/#concept-node-document
 */
internal class NodeDocumentTest {

    private fun template(): TreeNode = TreeNode.createElement("template")

    /** The contents of the innermost of the templates nested in this node. */
    private fun TreeNode.innermostContents(): TreeNode {
        var contents = this
        while (true) contents = contents.children.firstOrNull { it.isTemplate }?.templateContent ?: return contents
    }

    private fun head(html: String): TreeNode =
        HTMLParser().parse(html).findChildElement("html")!!.findChildElement("head")!!

    @Test
    fun `the adoption agency algorithm runs in deeply nested templates`() {
        val contents = head("<template>".repeat(DEPTH) + "<b><p></b>").innermostContents()
        assertEquals("<b></b><p><b></b></p>", contents.innerHtml())
    }

    @Test
    fun `content is patched in deeply nested templates`() {
        val html = "<template>".repeat(DEPTH) + "<?start name=\"x\"?>old<?end?><template for=x>new</template>"
        assertEquals("new", head(html).innermostContents().innerHtml())
    }

    @Test
    fun `nodes are removed and moved in deeply nested templates`() {
        val contents = head("<template>".repeat(DEPTH) + "<i></i><b></b>").innermostContents()
        contents.appendChild(contents.firstChild!!)
        assertEquals("<b></b><i></i>", contents.innerHtml())
        val removed = contents.firstChild!!
        contents.removeChild(removed)
        assertTrue(removed.nodeDocument!!.isInertTemplateDocument)
    }

    @Test
    fun `nested template contents share their document's inert template document`() {
        val document = HTMLParser().parse("<template><i></i><template><b></b></template></template>")
        val outer = document.findChildElement("html")!!.findChildElement("head")!!.firstChild!!
        val inert = assertNotNull(outer.templateContent!!.nodeDocument)
        assertTrue(inert.isInertTemplateDocument)
        assertNotSame(document, inert)
        assertSame(document, outer.nodeDocument)
        assertSame(inert, outer.templateContent!!.innermostContents().firstChild!!.nodeDocument)
    }

    @Test
    fun `a removed template's contents keep the document it was left with`() {
        val document = HTMLParser().parse("<template><template><b></b></template></template>")
        val head = document.findChildElement("html")!!.findChildElement("head")!!
        val outer = head.firstChild!!
        val inert = outer.templateContent!!.nodeDocument
        head.removeChild(outer)
        assertSame(document, outer.nodeDocument)
        assertSame(inert, outer.templateContent!!.innermostContents().nodeDocument)

        // The inner template is now the root that was left with a document, an inert one, which its contents use too
        val inner = outer.templateContent!!.firstChild!!
        outer.templateContent!!.removeChild(inner)
        assertSame(inert, inner.nodeDocument)
        assertSame(inert, inner.templateContent!!.firstChild!!.nodeDocument)
    }

    @Test
    fun `contents that another template takes over belong to its document`() {
        val document = HTMLParser().parse("<template></template>")
        val first = document.findChildElement("html")!!.findChildElement("head")!!.firstChild!!
        val inert = first.templateContent!!.nodeDocument
        val second = template()
        val contents = second.templateContent!!
        contents.appendChild(template())
        assertNotSame(inert, contents.nodeDocument)
        first.templateContent = contents
        assertSame(inert, contents.nodeDocument)
        assertSame(inert, contents.firstChild!!.templateContent!!.nodeDocument)
    }

    @Test
    fun `contents of a template that was never in a document have an inert document`() {
        val outer = template()
        val inner = template()
        assertNull(outer.nodeDocument)
        outer.templateContent!!.appendChild(inner)
        assertTrue(outer.templateContent!!.nodeDocument!!.isInertTemplateDocument)
        assertTrue(inner.templateContent!!.nodeDocument!!.isInertTemplateDocument)

        // Removing a node leaves it with the inert document made for it
        outer.templateContent!!.removeChild(inner)
        val inert = assertNotNull(inner.nodeDocument)
        assertTrue(inert.isInertTemplateDocument)
        assertSame(inert, inner.templateContent!!.nodeDocument)
    }

    private companion object {
        const val DEPTH = 100_000
    }
}
