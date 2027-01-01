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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TreeNodeStateTest {
    private val value = TreeNode.createElement("div")

    private fun <T> check(initial: T, changed: T, get: (TreeNode) -> T, set: (TreeNode, T) -> Unit) {
        for (node in listOf(TreeNode.createElement("option"), TreeNode.createDocument())) {
            assertEquals(initial, get(node))
            set(node, initial)
            assertEquals(initial, get(node))
            set(node, changed)
            assertEquals(changed, get(node))
            set(node, initial)
            assertEquals(initial, get(node))
        }
    }

    @Test
    fun flagsKeepTheirValue() {
        check(false, true, { it.parserCannotChangeMode }, { node, new -> node.parserCannotChangeMode = new })
        check(false, true, { it.isIframeSrcdoc }, { node, new -> node.isIframeSrcdoc = new })
        check(false, true, { it.isInertTemplateDocument }, { node, new -> node.isInertTemplateDocument = new })
        check(false, true, { it.parserInserted }, { node, new -> node.parserInserted = new })
        check(false, true, { it.selectedness }, { node, new -> node.selectedness = new })
        check(false, true, { it.dirtiness }, { node, new -> node.dirtiness = new })
        check(false, true, { it.selectedcontentDisabled }, { node, new -> node.selectedcontentDisabled = new })
    }

    @Test
    fun linksKeepTheirValue() {
        check(null, value, { it.host }, { node, new -> node.host = new })
        check(null, value, { it.templateContent }, { node, new -> node.templateContent = new })
        check(null, value, { it.insertionTarget }, { node, new -> node.insertionTarget = new })
        check(null, value, { it.insertionStartMarker }, { node, new -> node.insertionStartMarker = new })
        check(null, value, { it.insertionEndMarker }, { node, new -> node.insertionEndMarker = new })
        check(null, value, { it.formOwner }, { node, new -> node.formOwner = new })
        check(null, value, { it.sourceOption }, { node, new -> node.sourceOption = new })
        check(null, value, { it.cachedNearestAncestorSelect }, { node, new -> node.cachedNearestAncestorSelect = new })
    }

    @Test
    fun otherStateKeepsItsValue() {
        check(null, value as Any?, { it.contentsVersion }, { node, new -> node.contentsVersion = new })
        check(0, 2, { it.mutationDepth }, { node, new -> node.mutationDepth = new })
        check(
            null, mutableListOf(value), { it.queuedSelectedcontentUpdates },
            { node, new -> node.queuedSelectedcontentUpdates = new }
        )
        val element = TreeNode.createElement("p")
        assertNull(element.quirksMode)
        element.quirksMode = QuirksMode.QUIRKS
        assertEquals(QuirksMode.QUIRKS, element.quirksMode)
    }

    @Test
    fun namesAndIdsKeepTheirValue() {
        val element = TreeNode.createElement("a", Namespaces.SVG, "svg")
        assertEquals("svg", element.prefix)
        assertEquals("svg:a", element.name)
        element.selectedness = true
        assertEquals("svg", element.prefix)
        assertEquals("svg", element.cloneNode(subtree = false).prefix)
        assertNull(TreeNode.createElement("a").prefix)

        val doctype = TreeNode.createDocumentType("html", "a", "b")
        assertEquals("a" to "b", doctype.publicId to doctype.systemId)
        assertEquals(null to "", TreeNode.createDocumentType("html", null, "").let { it.publicId to it.systemId })
    }

    @Test
    fun settingTemplateContentMovesTheHost() {
        val template = TreeNode.createElement("template")
        val old = template.templateContent!!
        assertSame(template, old.host)
        val new = TreeNode.createDocumentFragment()
        template.templateContent = new
        assertNull(old.host)
        assertSame(template, new.host)
    }

    @Test
    fun templatesOfADocumentShareAnInertDocument() {
        val document = HTMLParser().parse("<template id=a></template><template id=b></template>")
        val inert = document.getElementById("a")!!.templateContent!!.nodeDocument!!
        assertTrue(inert.isInertTemplateDocument)
        assertFalse(document.isInertTemplateDocument)
        assertSame(inert, document.getElementById("b")!!.templateContent!!.nodeDocument)
    }

    @Test
    fun dataCanBeReadAndSetWhileAppending() {
        val text = TreeNode.createText("a")
        assertFalse(text.isAppendingData)
        text.appendData('b'.code)
        text.appendData("xcdx", 1, 3)
        assertTrue(text.isAppendingData)
        assertEquals("\"abcd\"", text.toString())
        assertTrue(text.isAppendingData)
        assertEquals("abcd", text.data)
        assertFalse(text.isAppendingData)
        text.appendData('e'.code)
        text.data = "f"
        assertFalse(text.isAppendingData)
        assertEquals("f", text.data)
        text.data = null
        assertNull(text.data)
        text.appendData('g'.code)
        assertEquals("g", text.data)
    }
}
