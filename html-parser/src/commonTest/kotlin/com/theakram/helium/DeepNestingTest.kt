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

package com.theakram.helium

import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Deeply nested markup, which the parser must handle without recursing and in time proportional to its length: each of
 * the [DEPTH] deep inputs takes minutes if inserting an element, looking for one in scope or handling an end tag goes
 * through the whole stack of open elements.
 */
internal class DeepNestingTest {

    private fun depthOf(node: TreeNode): Int {
        var depth = 0
        var current = node
        while (true) {
            current = (current.templateContent ?: current).children.firstOrNull() ?: return depth
            depth++
        }
    }

    private fun body(html: String): TreeNode =
        HTMLParser().parse(html).findChildElement("html")!!.findChildElement("body")!!

    @Test
    fun `nested block elements parse in linear time`() = assertEquals(DEPTH, depthOf(body("<div>".repeat(DEPTH))))

    @Test
    fun `nested formatting elements parse in linear time`() = assertEquals(DEPTH, depthOf(body("<b>".repeat(DEPTH))))

    @Test
    fun `nested foreign elements parse in linear time`() =
        assertEquals(DEPTH + 1, depthOf(body("<svg>" + "<g>".repeat(DEPTH))))

    @Test
    fun `nested templates parse in linear time`() =
        assertEquals(DEPTH, depthOf(body("<body>" + "<template>".repeat(DEPTH))))

    @Test
    fun `end tags without an open element are ignored in linear time`() {
        val parser = HTMLParser()
        parser.parse("<!doctype html><body>" + "<span>".repeat(DEPTH) + "</x>".repeat(DEPTH))
        // One for each end tag, and one for the elements still open at the end of the file
        assertEquals(DEPTH + 1, parser.errors.size)
    }

    @Test
    fun `deep trees convert to a tree string without overflowing the stack`() {
        // The indentation makes the string's length quadratic in the depth
        val depth = 5_000
        val lines = body("<div>".repeat(depth) + "x").toTreeString().lines()
        assertEquals(depth + 2, lines.size)
        assertEquals("| " + "  ".repeat(depth + 1) + "\"x\"", lines.last())
    }

    @Test
    fun `a new template can not be inserted into its own contents`() {
        val template = TreeNode.createElement("template")
        assertFailsWith<IllegalArgumentException> { template.templateContent!!.appendChild(template) }
        assertFailsWith<IllegalArgumentException> { template.appendChild(template) }
    }

    @Test
    fun `a template can be inserted into contents that another template has taken over`() {
        val template = TreeNode.createElement("template")
        val contents = template.templateContent!!
        TreeNode.createElement("template").templateContent = contents
        contents.appendChild(template)
        assertEquals(listOf(template), contents.children)
    }

    private companion object {
        const val DEPTH = 50_000
    }
}
