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
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

/**
 * ParentNode-querySelector-All-content.html and the nodes that ParentNode-querySelector-All.html and
 * Element-matches-init.js make from it, in web-platform-tests dom/nodes/
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomSelectorsPage {
    val document = parsePage(readWptDomFile("ParentNode-querySelector-All-content.html"))
    val element = document.byId("root").also { addSpecialElements(it) }

    /** A marked copy of [element]. Nothing in it may match when querying the original. */
    val outOfScope = element.deepCopy().also { copy ->
        copy.setAttribute("data-clone", "")
        copy.elements().forEach { it.setAttribute("data-clone", "") }
    }
    val detached = element.deepCopy()
    val fragment = TreeNode.createDocumentFragment().also { it.appendChild(element.deepCopy()) }

    private fun addSpecialElements(parent: TreeNode) {
        parent.appendChild(TreeNode.createElement("null"))
        parent.appendChild(TreeNode.createElement("undefined"))
        parent.appendChild(namespaceTest("any-namespace"))
        parent.appendChild(namespaceTest("no-namespace"))
        document.byId("attr-presence-i1").setAttributeNS("http://www.example.org/ns", "title", "")
    }

    private fun namespaceTest(id: String): TreeNode {
        val parent = TreeNode.createElement("div")
        parent.setAttribute("id", id)
        val namespaces = listOf(Namespaces.HTML, Namespaces.HTML, null, "http://www.example.org/ns")
        namespaces.forEachIndexed { index, namespace ->
            val div = TreeNode.createElement("div", namespace)
            div.setAttribute("id", "$id-div${index + 1}")
            parent.appendChild(div)
        }
        return parent
    }
}

internal fun TreeNode.elements(): List<TreeNode> = descendants().filter { it.type == NodeType.ELEMENT }.toList()

/** The selectors to test in [context], which is document, element, detached or fragment. */
internal fun List<WptSelector>.forContext(context: String, testType: Int): List<WptSelector> = filter {
    context !in it.exclude && "html" !in it.exclude && it.testType and testType != 0 && !it.needsUrl
}

// WPT opens the page at #target, and a Helium document has no URL
private val WptSelector.needsUrl: Boolean
    get() = selector == ":target" && expect.isNotEmpty()
